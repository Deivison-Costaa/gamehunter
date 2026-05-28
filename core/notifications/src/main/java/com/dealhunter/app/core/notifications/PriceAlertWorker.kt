package com.dealhunter.app.core.notifications

import android.app.Notification
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.dealhunter.app.core.data.database.dao.AlertLogDao
import com.dealhunter.app.core.data.database.dao.AllTimeLowUpdate
import com.dealhunter.app.core.data.database.dao.GameDao
import com.dealhunter.app.core.data.database.dao.PriceUpdate
import com.dealhunter.app.core.data.database.dao.SavedGameDao
import com.dealhunter.app.core.data.database.entity.AlertLogEntity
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
import com.dealhunter.app.core.network.mapper.ItadMapper.toPriceList
import com.dealhunter.app.core.network.service.ItadApiService
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import timber.log.Timber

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

@HiltWorker
class PriceAlertWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted params: WorkerParameters,
        private val savedGameDao: SavedGameDao,
        private val gameDao: GameDao,
        private val priceAlertRepository: PriceAlertRepository,
        private val itadApiService: ItadApiService,
        private val alertLogDao: AlertLogDao,
        private val checkPriceAlertsUseCase: CheckPriceAlertsUseCase,
        private val notifier: PriceAlertNotifier,
        private val userPreferences: UserPreferencesDataStore,
    ) : CoroutineWorker(context, params) {
        companion object {
            const val KEY_BYPASS_DEDUP = "bypass_dedup"
            private const val WORKER_NOTIFICATION_ID = 2001
        }

        override suspend fun getForegroundInfo(): ForegroundInfo {
            val notification = buildWorkerNotification()
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ForegroundInfo(
                    WORKER_NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
                )
            } else {
                ForegroundInfo(WORKER_NOTIFICATION_ID, notification)
            }
        }

        private fun buildWorkerNotification(): Notification = NotificationCompat
            .Builder(applicationContext, PriceAlertNotificationChannel.WORKER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("GameHunter")
            .setContentText("Verificando preços...")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setSilent(true)
            .build()

        override suspend fun doWork(): Result = runCatching {
            // Cap de tentativas: evita retry infinito em outage prolongado da API.
            if (runAttemptCount >= 5) {
                Timber.w("PriceAlertWorker: máximo de tentativas atingido, desistindo")
                return Result.success()
            }
            // Promove a foreground imediatamente — Android 14+ encerra workers longos
            // que não estejam em foreground. Com centenas de jogos, este worker pode
            // ultrapassar o limite de execução em background (~10 min).
            setForeground(getForegroundInfo())
            // Lê preferências de lojas habilitadas uma única vez por execução do worker.
            val disabledStores = runCatching { userPreferences.getDisabledStores().first() }.getOrDefault(emptySet())
            val keyshopEnabled = runCatching { userPreferences.getKeyshopEnabled().first() }.getOrDefault(true)
            val bypassDedup = inputData.getBoolean(KEY_BYPASS_DEDUP, false)
            val allGames = savedGameDao.getAllOnce()
            if (allGames.isEmpty()) {
                Timber.d("PriceAlertWorker: nenhum jogo salvo, encerrando")
                return Result.success()
            }
            Timber.d("PriceAlertWorker: %d jogos salvos encontrados", allGames.size)

            // Lookup de publishers para inferência de DRM quando o ITAD não declara
            // (ex.: Humble vendendo GTA V Enhanced sem `drm` — assume Rockstar pelo publisher).
            // Lookup tolerante a falha: jogos sem cache local ficam com publisher vazio
            // (inferência simplesmente não dispara para eles).
            val publisherByGameId = runCatching {
                gameDao.getByIds(allGames.map { it.gameId }).associate { it.id to it.publisher }
            }.getOrDefault(emptyMap())

            val globalAlert = priceAlertRepository.getGlobalAlert().first()
            val perGameAlerts =
                priceAlertRepository
                    .getAllGameAlertsOnce()
                    .associateBy { it.gameId }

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
                    alertLogDao
                        .getRecent(System.currentTimeMillis() - DEDUP_WINDOW_MS)
                        .map { it.gameId }
                        .toSet()
                }

            val allMatches = mutableListOf<MatchingDeal>()

            // 1) Verificar alertas e atualizar cache dos jogos COM alerta
            if (effectiveAlerts.isNotEmpty()) {
                Timber.d("PriceAlertWorker: verificando alertas para %d jogos", effectiveAlerts.size)
                val byStoreFilter =
                    effectiveAlerts.entries
                        .groupBy { (_, alert) -> alert.storeIds.sorted() }

                for ((storeIds, entries) in byStoreFilter) {
                    // KEYSHOP_STORE_ID (-1) é um sentinela interno — não é um ID de loja do ITAD
                    val itadStoreIds = storeIds.filter { it != KEYSHOP_STORE_ID }
                    val shopsParam = itadStoreIds.takeIf { it.isNotEmpty() }?.joinToString(",")
                    val gameIds = entries.map { (gameId, _) -> gameId }

                    gameIds.chunked(BATCH_SIZE).forEach { batch ->
                        runCatching {
                            val prices =
                                itadApiService.getPrices(
                                    country = "BR",
                                    vouchers = true,
                                    shops = shopsParam,
                                    ids = batch,
                                )

                            val priceUpdates = mutableListOf<PriceUpdate>()
                            val now = System.currentTimeMillis()
                            for (priceDto in prices) {
                                val alert = effectiveAlerts[priceDto.id] ?: continue
                                val freshPrices =
                                    applyPublisherInferenceToPrices(
                                        prices = priceDto
                                            .toPriceList()
                                            .filter { p ->
                                                p.currency.isInCurrency(EXPECTED_CURRENCY) &&
                                                    isShopAllowed(p.storeName, p.drm, disabledStores)
                                            },
                                        publisher = publisherByGameId[priceDto.id] ?: "",
                                        disabledStores = disabledStores,
                                    )

                                if (freshPrices.isNotEmpty()) {
                                    priceUpdates += PriceUpdate(priceDto.id, serializePrices(freshPrices), now)
                                }

                                if (priceDto.id in recentlyNotified) continue

                                val game = allGames.find { it.gameId == priceDto.id } ?: continue
                                val pricesForAlert =
                                    if (keyshopEnabled && !game.ignoreKeyshopFromBestPrice) {
                                        freshPrices.withKeyshop(game.keyshopPrice, game.keyshopCurrency)
                                    } else {
                                        freshPrices
                                    }
                                val matching = checkPriceAlertsUseCase(pricesForAlert, alert)
                                if (matching.isEmpty()) continue

                                val bestDeal = matching.minByOrNull { it.current } ?: continue

                                allMatches +=
                                    MatchingDeal(
                                        gameId = priceDto.id,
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
                            if (priceUpdates.isNotEmpty()) {
                                savedGameDao.updatePricesBatch(priceUpdates)
                            }
                        }.onFailure { Timber.e(it, "Erro ao verificar preços para batch $batch") }
                    }
                }
            }

            // 2) Atualizar cache de preços dos jogos SEM alerta (ou sem nenhum alerta configurado)
            val refreshedIds = effectiveAlerts.keys
            val remainingGames = allGames.filter { it.gameId !in refreshedIds }
            if (remainingGames.isNotEmpty()) {
                Timber.d("PriceAlertWorker: atualizando cache de %d jogos sem alerta", remainingGames.size)
                remainingGames.map { it.gameId }.chunked(BATCH_SIZE).forEach { batch ->
                    runCatching {
                        val batchPrices =
                            itadApiService.getPrices(
                                country = "BR",
                                deals = true,
                                vouchers = true,
                                ids = batch,
                            )
                        val priceUpdates = mutableListOf<PriceUpdate>()
                        val now = System.currentTimeMillis()
                        for (priceDto in batchPrices) {
                            val freshPrices =
                                applyPublisherInferenceToPrices(
                                    prices = priceDto.toPriceList().filter { p ->
                                        p.currency.isInCurrency(EXPECTED_CURRENCY) &&
                                            isShopAllowed(p.storeName, p.drm, disabledStores)
                                    },
                                    publisher = publisherByGameId[priceDto.id] ?: "",
                                    disabledStores = disabledStores,
                                )
                            if (freshPrices.isNotEmpty()) {
                                priceUpdates += PriceUpdate(priceDto.id, serializePrices(freshPrices), now)
                            }
                        }
                        if (priceUpdates.isNotEmpty()) savedGameDao.updatePricesBatch(priceUpdates)
                    }.onFailure { Timber.e(it, "Erro ao atualizar preços para batch sem alertas") }
                }
            }

            // 3) Atualizar allTimeLow de todos os jogos — processar por batch para evitar OOM.
            // Filtra moeda BRL e loja permitida para manter consistência com a UI (MyList card
            // exibe esse ATL salvo); ATL em USD ou de loja desativada seria fantasma.
            // Updates colecionados e aplicados via `updateAllTimeLowBatch` (1 transação por chunk)
            // pra evitar N emissões no Flow `getAll()` durante recomposição do MyList.
            val allIds = allGames.map { it.gameId }
            allIds.chunked(BATCH_SIZE).forEach { chunk ->
                runCatching {
                    val historyLows = itadApiService.getHistoryLow(ids = chunk)
                    val atlUpdates = buildList<AllTimeLowUpdate> {
                        for (hl in historyLows) {
                            val low = hl.low ?: continue
                            if (!low.price.currency.isInCurrency(EXPECTED_CURRENCY)) continue
                            if (!isStoreNameAllowed(low.shop.name, disabledStores)) continue
                            val dateMs =
                                try {
                                    java.time.Instant
                                        .parse(low.timestamp)
                                        .toEpochMilli()
                                } catch (_: Exception) {
                                    0L
                                }
                            val atlJson =
                                Json.encodeToString(
                                    mapOf(
                                        "price" to low.price.amount.toString(),
                                        "date" to dateMs.toString(),
                                        "storeName" to low.shop.name,
                                        "cut" to low.cut.toString(),
                                    ),
                                )
                            add(AllTimeLowUpdate(hl.id, atlJson))
                        }
                    }
                    if (atlUpdates.isNotEmpty()) {
                        savedGameDao.updateAllTimeLowBatch(atlUpdates)
                    }
                }.onFailure { Timber.w(it, "Erro ao atualizar allTimeLow para batch $chunk") }
            }

            // 4) Enviar notificações dos matches encontrados
            if (allMatches.isNotEmpty()) {
                Timber.d("PriceAlertWorker: %d ofertas encontradas, notificando", allMatches.size)
                notifier.notifyDeals(allMatches)

                if (!bypassDedup) {
                    allMatches.forEach { match ->
                        alertLogDao.insert(
                            AlertLogEntity(
                                gameId = match.gameId,
                                gameName = match.gameTitle,
                                currentPrice = match.price,
                                storeName = match.storeName,
                                storeId = match.storeId,
                                alertType = match.alert.alertType.name,
                                threshold = match.alert.threshold,
                                discount = match.discount,
                                dealUrl = match.dealUrl,
                            ),
                        )
                    }
                }
            } else {
                Timber.d("PriceAlertWorker: nenhuma oferta corresponde aos alertas")
            }

            Timber.d("PriceAlertWorker: concluído com sucesso")
            Result.success()
        }.getOrElse { e ->
            Timber.e(e, "PriceAlertWorker falhou")
            Result.retry()
        }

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
