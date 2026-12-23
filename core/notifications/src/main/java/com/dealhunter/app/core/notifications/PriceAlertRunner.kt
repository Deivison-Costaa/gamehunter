package com.dealhunter.app.core.notifications

import com.dealhunter.app.core.data.database.dao.AlertLogDao
import com.dealhunter.app.core.data.database.dao.AllTimeLowUpdate
import com.dealhunter.app.core.data.database.dao.GameDao
import com.dealhunter.app.core.data.database.dao.PriceUpdate
import com.dealhunter.app.core.data.database.dao.SavedGameDao
import com.dealhunter.app.core.data.database.entity.AlertLogEntity
import com.dealhunter.app.core.data.database.entity.SavedGameEntity
import com.dealhunter.app.core.data.datastore.UserPreferencesDataStore
import com.dealhunter.app.core.data.util.applyPublisherInferenceToPrices
import com.dealhunter.app.core.data.util.isInCurrency
import com.dealhunter.app.core.data.util.isShopAllowed
import com.dealhunter.app.core.data.util.isStoreNameAllowed
import com.dealhunter.app.core.domain.model.KEYSHOP_STORE_ID
import com.dealhunter.app.core.domain.model.Price
import com.dealhunter.app.core.domain.model.PriceAlert
import com.dealhunter.app.core.domain.repository.PriceAlertRepository
import com.dealhunter.app.core.domain.usecase.CheckPriceAlertsUseCase
import com.dealhunter.app.core.domain.util.suspendRunCatching
import com.dealhunter.app.core.network.dto.itad.ItadPriceDto
import com.dealhunter.app.core.network.mapper.ItadMapper.toPriceList
import com.dealhunter.app.core.network.service.ItadApiService
import com.dealhunter.app.core.network.util.parseIsoInstantMillis
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.time.Clock
import javax.inject.Inject

private const val BATCH_SIZE = 200
private const val DEDUP_WINDOW_MS = 22 * 60 * 60 * 1000L

/**
 * Moeda esperada para alertas e preços salvos no cache da MyList. As chamadas usam
 * `country=BR`, mas a ITAD ocasionalmente retorna entries em USD para lojas sem cobertura
 * BRL (ex: Humble Store em alguns jogos). Tratá-las como BRL dispararia alertas falsos
 * (`MAX_PRICE=50` matchando US$ 19.99 como se fosse R$ 19,99) e mostraria ATL fantasma.
 */
private const val EXPECTED_CURRENCY = "BRL"

data class MatchingDeal(
    val gameId: String,
    val gameTitle: String,
    val price: Double,
    val storeName: String,
    val storeId: String,
    val discount: Int,
    val dealUrl: String,
    val alert: PriceAlert,
    val currency: String,
)

/** Máximo de execuções do worker por ciclo (a 1ª mais as novas tentativas). */
const val MAX_ATTEMPTS = 5

enum class RunDecision { SUCCESS, RETRY, FAILURE }

/**
 * Resultado de uma execução. Só os lotes de preços dos jogos **com alerta** (fase 1) contam como
 * falha: são eles que decidem se um aviso deixou de ser enviado. As fases de cache de preços e de
 * menor preço histórico continuam tolerantes.
 */
data class RunReport(
    val batchesTotal: Int,
    val batchesFailed: Int,
) {
    val hasFailures: Boolean get() = batchesFailed > 0

    /** Falha parcial pede nova tentativa; no teto de tentativas, o ciclo termina como falha. */
    fun decide(attempt: Int): RunDecision = when {
        !hasFailures -> RunDecision.SUCCESS
        attempt < MAX_ATTEMPTS - 1 -> RunDecision.RETRY
        else -> RunDecision.FAILURE
    }

    fun failureReason(): String = "$batchesFailed de $batchesTotal lotes de preços falharam"
}

/** Quem exibe as notificações de oferta. Existe para o runner não depender de Android. */
interface AlertNotifier {
    /** `false` se o usuário (ou o sistema) bloqueou as notificações do app ou do canal de alertas. */
    fun areNotificationsEnabled(): Boolean

    fun notifyDeals(matches: List<MatchingDeal>)
}

/**
 * Lógica da verificação de alertas de preço, sem dependência de Android: lê os jogos salvos,
 * consulta a ITAD, atualiza o cache de preços e do menor preço histórico e notifica os
 * alertas que dispararam. O [PriceAlertWorker] só cuida do ciclo de vida do WorkManager.
 */
class PriceAlertRunner
    @Inject
    constructor(
        private val savedGameDao: SavedGameDao,
        private val gameDao: GameDao,
        private val priceAlertRepository: PriceAlertRepository,
        private val itadApiService: ItadApiService,
        private val alertLogDao: AlertLogDao,
        private val checkPriceAlertsUseCase: CheckPriceAlertsUseCase,
        private val notifier: AlertNotifier,
        private val userPreferences: UserPreferencesDataStore,
        private val clock: Clock,
    ) {
        /** Dados lidos uma única vez por execução e compartilhados pelas fases. */
        private class RunContext(
            val allGames: List<SavedGameEntity>,
            val disabledStores: Set<String>,
            val keyshopEnabled: Boolean,
            val publisherByGameId: Map<String, String>,
            val effectiveAlerts: Map<String, PriceAlert>,
            val recentlyNotified: Set<String>,
        )

        suspend fun run(bypassDedup: Boolean): RunReport {
            val context = loadContext(bypassDedup) ?: return RunReport(batchesTotal = 0, batchesFailed = 0)

            // 1) Verificar alertas e atualizar cache dos jogos COM alerta
            val check = checkAlertedGames(context)
            // 2) Atualizar cache de preços dos jogos SEM alerta
            refreshGamesWithoutAlert(context)
            // 3) Atualizar allTimeLow de todos os jogos
            refreshAllTimeLows(context)
            // 4) Enviar notificações dos matches encontrados
            notifyMatches(check.matches, bypassDedup)
            return RunReport(check.batchesTotal, check.batchesFailed)
        }

        private class AlertCheck(
            val matches: List<MatchingDeal>,
            val batchesTotal: Int,
            val batchesFailed: Int,
        )

        private suspend fun loadContext(bypassDedup: Boolean): RunContext? {
            // Lê preferências de lojas habilitadas uma única vez por execução.
            val disabledStores = suspendRunCatching { userPreferences.getDisabledStores().first() }.getOrDefault(emptySet())
            val keyshopEnabled = suspendRunCatching { userPreferences.getKeyshopEnabled().first() }.getOrDefault(true)
            val allGames = savedGameDao.getAllOnce()
            if (allGames.isEmpty()) {
                Timber.d("PriceAlertRunner: nenhum jogo salvo, encerrando")
                return null
            }
            Timber.d("PriceAlertRunner: %d jogos salvos encontrados", allGames.size)

            // Lookup de publishers para inferência de DRM quando o ITAD não declara
            // (ex.: Humble vendendo GTA V Enhanced sem `drm` — assume Rockstar pelo publisher).
            // Tolerante a falha: jogos sem cache local ficam com publisher vazio.
            val publisherByGameId = suspendRunCatching {
                gameDao.getByIds(allGames.map { it.gameId }).associate { it.id to it.publisher }
            }.getOrDefault(emptyMap())

            val globalAlert = priceAlertRepository.getGlobalAlert().first()
            val perGameAlerts = priceAlertRepository.getAllGameAlertsOnce().associateBy { it.gameId }
            val effectiveAlerts =
                allGames
                    .mapNotNull { game ->
                        val alert = perGameAlerts[game.gameId] ?: globalAlert ?: return@mapNotNull null
                        if (!alert.isEnabled) return@mapNotNull null
                        game.gameId to alert
                    }.toMap()

            val recentlyNotified =
                if (bypassDedup) {
                    emptySet()
                } else {
                    alertLogDao.getRecent(clock.millis() - DEDUP_WINDOW_MS).map { it.gameId }.toSet()
                }
            return RunContext(allGames, disabledStores, keyshopEnabled, publisherByGameId, effectiveAlerts, recentlyNotified)
        }

        private suspend fun checkAlertedGames(context: RunContext): AlertCheck {
            val effectiveAlerts = context.effectiveAlerts
            if (effectiveAlerts.isEmpty()) return AlertCheck(emptyList(), 0, 0)

            Timber.d("PriceAlertRunner: verificando alertas para %d jogos", effectiveAlerts.size)
            val allMatches = mutableListOf<MatchingDeal>()
            var batchesTotal = 0
            var batchesFailed = 0
            val byStoreFilter = effectiveAlerts.entries.groupBy { (_, alert) -> alert.storeIds.sorted() }

            for ((storeIds, entries) in byStoreFilter) {
                // KEYSHOP_STORE_ID (-1) é um sentinela interno — não é um ID de loja do ITAD
                val itadStoreIds = storeIds.filter { it != KEYSHOP_STORE_ID }
                val shopsParam = itadStoreIds.takeIf { it.isNotEmpty() }?.joinToString(",")

                entries.map { (gameId, _) -> gameId }.chunked(BATCH_SIZE).forEach { batch ->
                    batchesTotal++
                    suspendRunCatching {
                        val prices =
                            itadApiService.getPrices(
                                country = "BR",
                                vouchers = true,
                                shops = shopsParam,
                                ids = batch,
                            )
                        val priceUpdates = mutableListOf<PriceUpdate>()
                        val now = clock.millis()
                        for (priceDto in prices) {
                            val alert = effectiveAlerts[priceDto.id] ?: continue
                            val freshPrices = freshPricesFor(priceDto, context)
                            if (freshPrices.isNotEmpty()) {
                                priceUpdates += PriceUpdate(priceDto.id, serializePrices(freshPrices), now)
                            }
                            findMatch(priceDto.id, alert, freshPrices, context)?.let { allMatches += it }
                        }
                        if (priceUpdates.isNotEmpty()) {
                            savedGameDao.updatePricesBatch(priceUpdates)
                        }
                    }.onFailure {
                        batchesFailed++
                        Timber.e(it, "Erro ao verificar preços para batch $batch")
                    }
                }
            }
            return AlertCheck(allMatches, batchesTotal, batchesFailed)
        }

        /** Preços em BRL, de lojas permitidas, já com a inferência de DRM pelo publisher. */
        private fun freshPricesFor(
            priceDto: ItadPriceDto,
            context: RunContext,
        ): List<Price> = applyPublisherInferenceToPrices(
            prices = priceDto.toPriceList().filter { p ->
                p.currency.isInCurrency(EXPECTED_CURRENCY) && isShopAllowed(p.storeName, p.drm, context.disabledStores)
            },
            publisher = context.publisherByGameId[priceDto.id] ?: "",
            disabledStores = context.disabledStores,
        )

        /** Devolve a melhor oferta que dispara o [alert], ou `null` (já notificado, sem match). */
        private fun findMatch(
            gameId: String,
            alert: PriceAlert,
            freshPrices: List<Price>,
            context: RunContext,
        ): MatchingDeal? {
            if (gameId in context.recentlyNotified) return null
            val game = context.allGames.find { it.gameId == gameId } ?: return null
            val pricesForAlert =
                if (context.keyshopEnabled && !game.ignoreKeyshopFromBestPrice) {
                    freshPrices.withKeyshop(game.keyshopPrice, game.keyshopCurrency)
                } else {
                    freshPrices
                }
            val bestDeal = checkPriceAlertsUseCase(pricesForAlert, alert).minByOrNull { it.current } ?: return null
            return MatchingDeal(
                gameId = gameId,
                gameTitle = game.title,
                price = bestDeal.current,
                storeName = bestDeal.storeName,
                storeId = bestDeal.storeId,
                discount = bestDeal.cut,
                dealUrl = bestDeal.url,
                alert = alert,
                currency = bestDeal.currency,
            )
        }

        private suspend fun refreshGamesWithoutAlert(context: RunContext) {
            val remainingGames = context.allGames.filter { it.gameId !in context.effectiveAlerts.keys }
            if (remainingGames.isEmpty()) return

            Timber.d("PriceAlertRunner: atualizando cache de %d jogos sem alerta", remainingGames.size)
            remainingGames.map { it.gameId }.chunked(BATCH_SIZE).forEach { batch ->
                suspendRunCatching {
                    val batchPrices =
                        itadApiService.getPrices(
                            country = "BR",
                            deals = true,
                            vouchers = true,
                            ids = batch,
                        )
                    val now = clock.millis()
                    val priceUpdates =
                        batchPrices.mapNotNull { priceDto ->
                            val freshPrices = freshPricesFor(priceDto, context)
                            if (freshPrices.isEmpty()) null else PriceUpdate(priceDto.id, serializePrices(freshPrices), now)
                        }
                    if (priceUpdates.isNotEmpty()) savedGameDao.updatePricesBatch(priceUpdates)
                }.onFailure { Timber.e(it, "Erro ao atualizar preços para batch sem alertas") }
            }
        }

        // Filtra moeda BRL e loja permitida para manter consistência com a UI (MyList card
        // exibe esse ATL salvo); ATL em USD ou de loja desativada seria fantasma. Processa por
        // batch para evitar OOM, com 1 transação por chunk (`updateAllTimeLowBatch`).
        private suspend fun refreshAllTimeLows(context: RunContext) {
            context.allGames.map { it.gameId }.chunked(BATCH_SIZE).forEach { chunk ->
                suspendRunCatching {
                    val atlUpdates =
                        itadApiService.getHistoryLow(ids = chunk).mapNotNull { hl ->
                            val low = hl.low ?: return@mapNotNull null
                            val allowed =
                                low.price.currency.isInCurrency(EXPECTED_CURRENCY) &&
                                    isStoreNameAllowed(low.shop.name, context.disabledStores)
                            if (!allowed) return@mapNotNull null
                            val atlJson =
                                Json.encodeToString(
                                    mapOf(
                                        "price" to low.price.amount.toString(),
                                        "date" to parseIsoInstantMillis(low.timestamp).toString(),
                                        "storeName" to low.shop.name,
                                        "cut" to low.cut.toString(),
                                    ),
                                )
                            AllTimeLowUpdate(hl.id, atlJson)
                        }
                    if (atlUpdates.isNotEmpty()) {
                        savedGameDao.updateAllTimeLowBatch(atlUpdates)
                    }
                }.onFailure { Timber.w(it, "Erro ao atualizar allTimeLow para batch $chunk") }
            }
        }

        private suspend fun notifyMatches(
            allMatches: List<MatchingDeal>,
            bypassDedup: Boolean,
        ) {
            if (allMatches.isEmpty()) {
                Timber.d("PriceAlertRunner: nenhuma oferta corresponde aos alertas")
                return
            }
            if (!notifier.areNotificationsEnabled()) {
                // Sem permissão não há como avisar: não grava o log, para o alerta ainda poder
                // disparar quando o usuário reativar as notificações.
                Timber.w("PriceAlertRunner: notificações desativadas, %d ofertas não enviadas", allMatches.size)
                return
            }
            Timber.d("PriceAlertRunner: %d ofertas encontradas, notificando", allMatches.size)

            // Grava o log ANTES de notificar (numa única transação): se o processo morrer entre os
            // dois passos, a próxima execução não repete a notificação. Se a notificação falhar
            // com exceção, desfaz o log para a nova tentativa do worker ainda poder avisar.
            val logIds = if (bypassDedup) emptyList() else alertLogDao.insertAll(allMatches.map { it.toLog() })
            try {
                notifier.notifyDeals(allMatches)
            } catch (e: Exception) {
                if (logIds.isNotEmpty()) alertLogDao.deleteByIds(logIds)
                throw e
            }
        }

        private fun MatchingDeal.toLog() = AlertLogEntity(
            gameId = gameId,
            gameName = gameTitle,
            currentPrice = price,
            storeName = storeName,
            storeId = storeId,
            alertType = alert.alertType.name,
            threshold = alert.threshold,
            discount = discount,
            dealUrl = dealUrl,
            sentAt = clock.millis(),
        )

        private fun List<Price>.withKeyshop(
            keyshopPrice: Double?,
            keyshopCurrency: String?,
        ): List<Price> {
            val kp = keyshopPrice ?: return this
            // Só adiciona preço do keyshop à lista de comparação se a moeda for compatível
            // com os preços regulares — comparar USD com BRL como Double causaria alertas
            // disparando no preço errado (ex.: MAX_PRICE=50 BRL vs keyshop=19.99 USD).
            val regularCurrency = firstOrNull()?.currency ?: "BRL"
            val ksoCurrency = keyshopCurrency ?: "BRL"
            if (ksoCurrency != regularCurrency) return this
            val cheapestRegular = minByOrNull { it.current }?.regular ?: 0.0
            val regular =
                if (cheapestRegular > 0) {
                    cheapestRegular
                } else {
                    firstOrNull { it.regular > 0 }?.regular ?: kp
                }
            val cut = if (regular > 0) ((1.0 - kp / regular) * 100).toInt().coerceIn(0, 100) else 0
            return this +
                Price(
                    current = kp,
                    regular = regular,
                    cut = cut,
                    storeName = "Keyshop",
                    storeId = "keyshop",
                    url = "",
                    currency = keyshopCurrency ?: "BRL",
                )
        }

        private fun serializePrices(prices: List<Price>): String = Json.encodeToString(
            prices.map { p ->
                mapOf(
                    "current" to p.current.toString(),
                    "regular" to p.regular.toString(),
                    "cut" to p.cut.toString(),
                    "storeName" to p.storeName,
                    "storeId" to p.storeId,
                    "url" to p.url,
                    "drm" to p.drm,
                    "currency" to p.currency,
                    "voucher" to (p.voucher ?: ""),
                    "flag" to (p.flag ?: ""),
                )
            },
        )
    }
