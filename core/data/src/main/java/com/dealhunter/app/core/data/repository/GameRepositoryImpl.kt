package com.dealhunter.app.core.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.dealhunter.app.core.data.database.dao.DealDao
import com.dealhunter.app.core.data.database.dao.GameDao
import com.dealhunter.app.core.data.database.entity.DealEntity
import com.dealhunter.app.core.data.database.entity.GameEntity
import com.dealhunter.app.core.data.datastore.ApiKeyDataStore
import com.dealhunter.app.core.data.datastore.UserPreferencesDataStore
import com.dealhunter.app.core.data.repository.paging.DealsPagingSource
import com.dealhunter.app.core.data.repository.paging.GameSearchPagingSource
import com.dealhunter.app.core.data.repository.paging.PopularDealsPagingSource
import com.dealhunter.app.core.data.util.DelistedSteamAppIds
import com.dealhunter.app.core.data.util.ShortLivedCache
import com.dealhunter.app.core.data.util.isInCurrency
import com.dealhunter.app.core.data.util.isShopAllowed
import com.dealhunter.app.core.data.util.isStoreNameAllowed
import com.dealhunter.app.core.domain.model.AchievementsHighlight
import com.dealhunter.app.core.domain.model.AllTimeLow
import com.dealhunter.app.core.domain.model.Coupon
import com.dealhunter.app.core.domain.model.CriticTier
import com.dealhunter.app.core.domain.model.Deal
import com.dealhunter.app.core.domain.model.Game
import com.dealhunter.app.core.domain.model.GameBundle
import com.dealhunter.app.core.domain.model.GameDlc
import com.dealhunter.app.core.domain.model.GameSubscription
import com.dealhunter.app.core.domain.model.GameTrailer
import com.dealhunter.app.core.domain.model.HighlightedAchievement
import com.dealhunter.app.core.domain.model.KeyshopPrice
import com.dealhunter.app.core.domain.model.Price
import com.dealhunter.app.core.domain.model.PriceHistory
import com.dealhunter.app.core.domain.model.SteamAchievement
import com.dealhunter.app.core.domain.model.SteamAchievements
import com.dealhunter.app.core.domain.model.SteamCategory
import com.dealhunter.app.core.domain.model.SteamPackage
import com.dealhunter.app.core.domain.model.SteamUserReviews
import com.dealhunter.app.core.domain.model.Store
import com.dealhunter.app.core.domain.model.StoreCoupons
import com.dealhunter.app.core.domain.pricing.ItadFlag
import com.dealhunter.app.core.domain.pricing.discountPercent
import com.dealhunter.app.core.domain.pricing.isFreeOffer
import com.dealhunter.app.core.domain.pricing.withHistoryLow
import com.dealhunter.app.core.domain.pricing.withKeyshopOffer
import com.dealhunter.app.core.domain.repository.DealsFilter
import com.dealhunter.app.core.domain.repository.GameMedia
import com.dealhunter.app.core.domain.repository.GameRepository
import com.dealhunter.app.core.network.dto.itad.ItadDealDto
import com.dealhunter.app.core.network.dto.steam.SteamAppDetailsDataDto
import com.dealhunter.app.core.network.dto.steam.SteamAppDetailsEntryDto
import com.dealhunter.app.core.network.dto.steam.extractRequirementString
import com.dealhunter.app.core.network.mapper.EpicMapper
import com.dealhunter.app.core.network.mapper.FreeToGameMapper
import com.dealhunter.app.core.network.mapper.GamerPowerMapper
import com.dealhunter.app.core.network.mapper.GgDealsMapper.toKeyshopPrice
import com.dealhunter.app.core.network.mapper.ItadMapper
import com.dealhunter.app.core.network.mapper.ItadMapper.toPrice
import com.dealhunter.app.core.network.mapper.SteamStoreMapper.toDlc
import com.dealhunter.app.core.network.mapper.SteamStoreMapper.toDlcAppIds
import com.dealhunter.app.core.network.mapper.SteamStoreMapper.toPackageIds
import com.dealhunter.app.core.network.service.EpicFreeGamesApiService
import com.dealhunter.app.core.network.service.FreeToGameApiService
import com.dealhunter.app.core.network.service.GamerPowerApiService
import com.dealhunter.app.core.network.service.GgDealsApiService
import com.dealhunter.app.core.network.service.ItadApiService
import com.dealhunter.app.core.network.service.RawgApiService
import com.dealhunter.app.core.network.service.SteamApiService
import com.dealhunter.app.core.network.service.SteamStoreApiService
import com.dealhunter.app.core.network.util.parseIsoInstantMillis
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import timber.log.Timber
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

private val json = Json { ignoreUnknownKeys = true }

/**
 * Moeda esperada em todos os retornos de preço da ITAD. As chamadas usam `country=BR`, então
 * a maioria das lojas devolve `BRL`. Entries em outras moedas (ex: Humble Store que não tem
 * cobertura BRL pra alguns jogos retorna USD) são silenciosamente descartadas para evitar
 * comparações aritméticas catastróficas (US$ 20.99 sendo lido como R$ 20,99 daria ATL fantasma).
 */
private const val EXPECTED_CURRENCY = "BRL"

private fun String?.isExpectedCurrency(): Boolean = isInCurrency(EXPECTED_CURRENCY)

// DTOs internos para serializar modelos de domínio como JSON em colunas TEXT do Room.

@kotlinx.serialization.Serializable
private data class GameTrailerJson(
    val name: String,
    val thumbnailUrl: String,
    val mp4Url: String,
)

private fun GameTrailer.toJson() = GameTrailerJson(name, thumbnailUrl, mp4Url)

private fun GameTrailerJson.toDomain() = GameTrailer(name, thumbnailUrl, mp4Url)

@kotlinx.serialization.Serializable
private data class SteamCategoryJson(
    val id: Int,
    val description: String,
)

@kotlinx.serialization.Serializable
private data class AchievementHighlightedJson(
    val name: String,
    val iconUrl: String,
)

@Singleton
class GameRepositoryImpl
    @Inject
    constructor(
        private val itadApiService: ItadApiService,
        private val rawgApiService: RawgApiService,
        private val steamStoreApiService: SteamStoreApiService,
        private val steamApiService: SteamApiService,
        private val epicService: EpicFreeGamesApiService,
        private val f2pService: FreeToGameApiService,
        private val gamerPowerService: GamerPowerApiService,
        private val ggDealsApiService: GgDealsApiService,
        private val apiKeyDataStore: ApiKeyDataStore,
        private val gameDao: GameDao,
        private val dealDao: DealDao,
        private val userPreferences: UserPreferencesDataStore,
        private val clock: Clock,
    ) : GameRepository {
        // `appdetails` é pedido por vários caminhos ao abrir um jogo (detalhe, mídia, DLCs, pacotes):
        // respostas de sucesso valem 5 min e pedidos simultâneos dividem uma única chamada.
        private val appDetailsCache = ShortLivedCache<Map<String, SteamAppDetailsEntryDto>>(clock, APP_DETAILS_TTL_MS)

        private suspend fun appDetails(
            appId: String,
            language: String = "english",
        ): Map<String, SteamAppDetailsEntryDto> {
            val loadDetails: suspend () -> Map<String, SteamAppDetailsEntryDto> = {
                steamStoreApiService.getAppDetails(appIds = appId, language = language)
            }
            return appDetailsCache.get("$appId|$language", loadDetails)
        }

        private companion object {
            const val ROOM_IN_CHUNK = 500
            const val HISTORY_LOW_CHUNK = 50
            const val GAME_INFO_PARALLELISM = 4
            const val APP_DETAILS_TTL_MS = 5 * 60 * 1_000L // 5 min
            const val DEALS_TTL_MS = 5 * 60 * 1_000L // 5 min
            const val GAME_TTL_MS = 24 * 60 * 60 * 1_000L // 24h
            const val STORE_PAGE_MAX_BYTES = 512 * 1024 // 512 KB — suficiente para o carousel no topo
            const val MAX_COVER_ENRICHMENTS = 5
            const val STEAM_SHOP_ID = 61 // ID da loja Steam no ITAD
            const val MAX_TITLE_FALLBACKS = 25 // teto de lookups por título quando o batch sub/app não resolve
            const val FRONTPAGE_HTML_MAX_BYTES = 512 * 1024 // 512 KiB — suficiente para o topo onde o banner aparece
        }

        private val coverSemaphore = Semaphore(3)

        private val storesMutex = Mutex()

        // Cache da lista RAW (sem filtro de disabledStores) — o filtro é aplicado a cada chamada,
        // garantindo que toggles em Configurações se reflitam imediatamente no seletor de lojas
        // mesmo dentro do TTL.
        private var cachedStoresRaw: Pair<List<Store>, Long>? = null

        override suspend fun getGameCachedOnly(gameId: String): Game? = gameDao.getById(gameId)?.toDomain()?.withDelistedSteamAppId()

        // Jogos deslistados da Steam (Rocket League etc.) não trazem appid do ITAD; recupera
        // do override em memória para que keyshop e demais features Steam voltem a funcionar.
        private fun Game.withDelistedSteamAppId(): Game = if (steamAppId == null) {
            DelistedSteamAppIds.lookup(title)?.let { copy(steamAppId = it) } ?: this
        } else {
            this
        }

        override suspend fun getGame(gameId: String): Game? {
            val cached =
                gameDao.getById(gameId)?.let { entity ->
                    // Deslistado já em cache com appid null: recupera do override e persiste,
                    // para keyshop/reviews/ProtonDB voltarem sem esperar o TTL expirar.
                    if (entity.steamAppId == null) {
                        DelistedSteamAppIds.lookup(entity.title)?.let { appId ->
                            runCatching { gameDao.updateSteamAppIdIfMissing(gameId, appId) }
                            entity.copy(steamAppId = appId)
                        } ?: entity
                    } else {
                        entity
                    }
                }
            // cachedAt=0 marca entidade parcial (inserida por deals enrichment sem dados completos).
            // Só serve o cache se veio de um fetch completo (cachedAt > 0) e ainda não expirou.
            if (cached != null && cached.cachedAt > 0L && !isCacheExpired(cached.cachedAt, GAME_TTL_MS)) {
                // shortDescription/description podem estar vazios em jogos cacheados antes da feature.
                // Faz uma chamada pontual ao appdetails para preenchê-los sem expirar o cache.
                if ((
                        cached.shortDescription.isEmpty() ||
                            cached.description.isEmpty() ||
                            cached.minimumRequirements.isEmpty() ||
                            cached.steamCategories == "[]"
                    ) &&
                    cached.steamAppId != null
                ) {
                    return runCatching {
                        val data = appDetails(cached.steamAppId.toString(), "brazilian")
                            .get(cached.steamAppId.toString())
                            ?.takeIf { it.success }
                            ?.data
                        val shortDesc = data?.shortDescription?.takeIf { it.isNotEmpty() }
                        val longDesc = data?.detailedDescription?.takeIf { it.isNotEmpty() }?.trim()
                        val minReqs = extractRequirementText(data?.pcRequirements.extractRequirementString("minimum"))
                        val recReqs = extractRequirementText(data?.pcRequirements.extractRequirementString("recommended"))
                        val cats = data
                            ?.categories
                            ?.takeIf { it.isNotEmpty() }
                            ?.let { json.encodeToString(it.map { c -> SteamCategoryJson(c.id, c.description) }) }
                        val achTotal = data?.achievements?.total ?: 0
                        val achHighlighted = data
                            ?.achievements
                            ?.highlighted
                            ?.let { json.encodeToString(it.map { a -> AchievementHighlightedJson(a.name, a.path) }) }
                        val updated = cached.copy(
                            shortDescription = shortDesc ?: cached.shortDescription,
                            description = longDesc ?: cached.description,
                            minimumRequirements = minReqs ?: cached.minimumRequirements,
                            recommendedRequirements = recReqs ?: cached.recommendedRequirements,
                            steamCategories = cats ?: cached.steamCategories,
                            achievementsTotal = if (achTotal > 0) achTotal else cached.achievementsTotal,
                            achievementsHighlighted = achHighlighted ?: cached.achievementsHighlighted,
                        )
                        gameDao.upsert(updated)
                        updated.toDomain()
                    }.getOrDefault(cached.toDomain())
                }
                return cached.toDomain()
            }
            return try {
                val info = itadApiService.getGameInfo(gameId)

                // Reviews: flat list keyed by source
                val steamReview = info.reviews.firstOrNull { it.source.equals("steam", ignoreCase = true) }
                val ocReview = info.reviews.firstOrNull { it.source.equals("opencritic", ignoreCase = true) }
                val openCriticScore = ocReview?.score?.takeIf { it > 0 }

                // Cover: prefer highest-res banner, fallback to boxart, then Steam CDN
                val coverUrl =
                    info.assets?.banner600
                        ?: info.assets?.banner400
                        ?: info.assets?.banner300
                        ?: info.assets?.banner145
                        ?: info.assets?.boxart
                        ?: info.appid?.let { "https://cdn.akamai.steamstatic.com/steam/apps/$it/header.jpg" }

                val parsedDate = parseItadReleaseDate(info.releaseDate)
                Timber.d("ITAD getGameInfo id=%s rawReleaseDate='%s' parsed=%s", gameId, info.releaseDate, parsedDate)

                // Preservar screenshots/trailers/rawgId já persistidos por fetchSteamMedia ou RAWG —
                // o upsert cego zeraria esses campos a cada expiração de TTL de 24h.
                val existing = cached // já lido acima; reusar para não fazer outra query
                val entity =
                    GameEntity(
                        id = info.id,
                        title = info.title,
                        coverUrl = coverUrl,
                        developer = info.developers.firstOrNull()?.name ?: "",
                        publisher = info.publishers.firstOrNull()?.name ?: "",
                        genres = json.encodeToString(info.tags),
                        tags = json.encodeToString(info.tags),
                        criticScore = openCriticScore,
                        steamAppId = info.appid ?: DelistedSteamAppIds.lookup(info.title),
                        releaseDate = parsedDate,
                        screenshotUrls = existing?.screenshotUrls ?: "[]",
                        trailerUrls = existing?.trailerUrls ?: "[]",
                        trailers = existing?.trailers ?: "[]",
                        rawgId = existing?.rawgId,
                        shortDescription = existing?.shortDescription ?: "",
                        description = existing?.description ?: "",
                        minimumRequirements = existing?.minimumRequirements ?: "",
                        recommendedRequirements = existing?.recommendedRequirements ?: "",
                        steamCategories = existing?.steamCategories ?: "[]",
                        achievementsTotal = existing?.achievementsTotal ?: 0,
                        achievementsHighlighted = existing?.achievementsHighlighted ?: "[]",
                        steamScore = steamReview?.score?.takeIf { it > 0 } ?: existing?.steamScore,
                        steamText = steamReview?.score?.takeIf { it > 0 }?.let { steamScoreText(it) } ?: existing?.steamText,
                        steamReviewCount = steamReview?.count?.takeIf { it > 0 } ?: existing?.steamReviewCount,
                        cachedAt = clock.millis(),
                    )
                gameDao.upsert(entity)

                // Busca shortDescription, description e campos Steam quando ainda estão vazios.
                // Feito aqui para que estejam disponíveis na primeira renderização, sem depender
                // do ciclo de mídia.
                val finalEntity = if (info.appid != null &&
                    (
                        entity.shortDescription.isEmpty() ||
                            entity.description.isEmpty() ||
                            entity.minimumRequirements.isEmpty() ||
                            entity.steamCategories == "[]"
                    )
                ) {
                    runCatching {
                        val data = appDetails(info.appid.toString(), "brazilian")
                            .get(info.appid.toString())
                            ?.takeIf { it.success }
                            ?.data
                        val shortDesc = data?.shortDescription?.takeIf { it.isNotEmpty() }
                        val longDesc = data?.detailedDescription?.takeIf { it.isNotEmpty() }?.trim()
                        val minReqs = extractRequirementText(data?.pcRequirements.extractRequirementString("minimum"))
                        val recReqs = extractRequirementText(data?.pcRequirements.extractRequirementString("recommended"))
                        val cats = data
                            ?.categories
                            ?.takeIf { it.isNotEmpty() }
                            ?.let { json.encodeToString(it.map { c -> SteamCategoryJson(c.id, c.description) }) }
                        val achTotal = data?.achievements?.total ?: 0
                        val achHighlighted = data
                            ?.achievements
                            ?.highlighted
                            ?.let { json.encodeToString(it.map { a -> AchievementHighlightedJson(a.name, a.path) }) }
                        val updated = entity.copy(
                            shortDescription = shortDesc ?: entity.shortDescription,
                            description = longDesc ?: entity.description,
                            minimumRequirements = minReqs ?: entity.minimumRequirements,
                            recommendedRequirements = recReqs ?: entity.recommendedRequirements,
                            steamCategories = cats ?: entity.steamCategories,
                            achievementsTotal = if (achTotal > 0) achTotal else entity.achievementsTotal,
                            achievementsHighlighted = achHighlighted ?: entity.achievementsHighlighted,
                        )
                        gameDao.upsert(updated)
                        updated
                    }.getOrDefault(entity)
                } else {
                    entity
                }

                finalEntity.toDomain().copy(
                    criticScore = openCriticScore,
                    genres = info.tags,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "getGame failed for id=$gameId")
                // Sem nenhum cache, não há o que mostrar: repassa a falha para a tela exibir o erro
                // e o "Tentar novamente", em vez de devolver null e deixar o detalhe vazio.
                cached?.toDomain() ?: throw e
            }
        }

        override fun searchGames(query: String): Flow<PagingData<Game>> = Pager(
            config = PagingConfig(pageSize = 20, prefetchDistance = 5, maxSize = 200, enablePlaceholders = false),
            pagingSourceFactory = { GameSearchPagingSource(itadApiService, query) },
        ).flow

        override suspend fun getGamePrices(gameId: String): List<Price> {
            val pricesResponse = itadApiService.getPrices(ids = listOf(gameId), vouchers = true)
            val storeLowMap =
                runCatching {
                    itadApiService
                        .getStoreLow(ids = listOf(gameId))
                        .firstOrNull { it.id == gameId }
                        ?.lows
                        ?.associate { it.shop.id to (it.price.amount to it.cut) }
                        ?: emptyMap()
                }.getOrDefault(emptyMap())

            val disabledStores = runCatching { userPreferences.getDisabledStores().first() }.getOrDefault(emptySet())
            return pricesResponse
                .firstOrNull { it.id == gameId }
                ?.deals
                ?.filter { item ->
                    val shopOk = isShopAllowed(
                        shopName = item.shop.name,
                        drmName = item.drm.joinToString(", ") { it.name },
                        disabledStores = disabledStores,
                    )
                    shopOk && item.price.currency.isExpectedCurrency()
                }?.map { item ->
                    val (slPrice, slCut) = storeLowMap[item.shop.id] ?: (null to 0)
                    item.toPrice(storeLow = slPrice, storeLowCut = slCut)
                } ?: emptyList()
        }

        override suspend fun getGamePricesBatch(gameIds: List<String>): Map<String, List<Price>> {
            if (gameIds.isEmpty()) return emptyMap()
            return try {
                val pricesResponse = itadApiService.getPrices(ids = gameIds, vouchers = true)
                val disabledStores = runCatching { userPreferences.getDisabledStores().first() }.getOrDefault(emptySet())
                pricesResponse.associate { priceDto ->
                    val prices =
                        priceDto.deals
                            .filter { item ->
                                val shopOk = isShopAllowed(
                                    shopName = item.shop.name,
                                    drmName = item.drm.joinToString(", ") { it.name },
                                    disabledStores = disabledStores,
                                )
                                shopOk && item.price.currency.isExpectedCurrency()
                            }.map { item -> item.toPrice() }
                    priceDto.id to prices
                }
            } catch (e: Exception) {
                Timber.e(e, "getGamePricesBatch failed")
                emptyMap()
            }
        }

        override suspend fun getAllTimeLow(
            gameId: String,
            withWindows: Boolean,
            steamAppId: Int?,
        ): AllTimeLow? {
            // Dois modos:
            //  • withWindows=true (GameDetail): retorna placeholder com apenas `regularPrice` para
            //    calcular o cut% no card. O ViewModel preenche price/date/storeName/janelas a partir
            //    do priceHistory (fonte única para Todos os tempos / Último ano / Últimos 3 meses).
            //  • withWindows=false (MyListViewModel.refreshPrices): retorna o ATL all-time tradicional
            //    via /games/historylow/v1 (1 request, sem priceHistory). MyList só exibe o ATL no card
            //    e não usa janelas.
            return if (withWindows) {
                fetchAtlPlaceholderWithRegular(gameId, steamAppId)
            } else {
                fetchAtlTraditional(gameId)
            }
        }

        override suspend fun getAllTimeLowBatch(gameIds: List<String>): Map<String, AllTimeLow?> {
            if (gameIds.isEmpty()) return emptyMap()
            val disabledStores = runCatching { userPreferences.getDisabledStores().first() }.getOrDefault(emptySet())
            val result = mutableMapOf<String, AllTimeLow?>()
            for (chunk in gameIds.distinct().chunked(HISTORY_LOW_CHUNK)) {
                // Bloco com falha fica de fora do mapa: o chamador mantém o valor que já tinha.
                val response =
                    try {
                        itadApiService.getHistoryLow(ids = chunk)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Timber.e(e, "getAllTimeLowBatch failed for %d ids", chunk.size)
                        continue
                    }
                val byId = response.associateBy { it.id }
                for (id in chunk) {
                    result[id] =
                        byId[id]
                            ?.low
                            ?.takeIf { isStoreNameAllowed(it.shop.name, disabledStores) }
                            ?.takeIf { it.price.currency.isExpectedCurrency() }
                            ?.let {
                                AllTimeLow(
                                    price = it.price.amount,
                                    date = parseIsoInstantMillis(it.timestamp),
                                    storeName = it.shop.name,
                                    cut = it.cut,
                                )
                            }
                }
            }
            return result
        }

        private suspend fun fetchAtlTraditional(gameId: String): AllTimeLow? = try {
            val response = itadApiService.getHistoryLow(ids = listOf(gameId))
            val disabledStores = runCatching { userPreferences.getDisabledStores().first() }
                .getOrDefault(emptySet())
            // Filtro de loja desativada preserva o comportamento original do getAllTimeLow:
            // se o ATL all-time é de uma loja que o usuário desabilitou, retorna null para
            // o MyList card (consistente com a tela de detalhes). Filtro de moeda evita que
            // entries em USD/EUR (lojas sem cobertura BRL) virem ATL falso.
            val low = response
                .firstOrNull { it.id == gameId }
                ?.low
                ?.takeIf { isStoreNameAllowed(it.shop.name, disabledStores) }
                ?.takeIf { it.price.currency.isExpectedCurrency() }
            low?.let {
                AllTimeLow(
                    price = it.price.amount,
                    date = parseIsoInstantMillis(it.timestamp),
                    storeName = it.shop.name,
                    cut = it.cut,
                )
            }
        } catch (e: Exception) {
            Timber.e(e, "fetchAtlTraditional failed for id=$gameId")
            null
        }

        private suspend fun fetchAtlPlaceholderWithRegular(
            gameId: String,
            steamAppId: Int?,
        ): AllTimeLow? = try {
            coroutineScope {
                val pricesDeferred = async {
                    runCatching { itadApiService.getPrices(ids = listOf(gameId)) }.getOrNull()
                }
                val steamDetailsDeferred = if (steamAppId != null) {
                    async {
                        runCatching {
                            appDetails(steamAppId.toString())
                        }.getOrNull()
                    }
                } else {
                    null
                }

                val steamPriceOverview = steamDetailsDeferred
                    ?.await()
                    ?.get(steamAppId.toString())
                    ?.takeIf { it.success }
                    ?.data
                    ?.priceOverview
                    ?.takeIf { it.currency.isExpectedCurrency() }
                val regularFromSteam = steamPriceOverview
                    ?.initial
                    ?.takeIf { it > 0 }
                    ?.let { it / 100.0 }
                val regularFromPrices = pricesDeferred
                    .await()
                    ?.firstOrNull { it.id == gameId }
                    ?.deals
                    ?.firstOrNull { it.regular.amount > 0.0 && it.regular.currency.isExpectedCurrency() }
                    ?.regular
                    ?.amount
                val regularPrice = regularFromSteam ?: regularFromPrices

                AllTimeLow(price = 0.0, date = 0L, storeName = "", cut = 0, regularPrice = regularPrice)
            }
        } catch (e: Exception) {
            Timber.e(e, "fetchAtlPlaceholderWithRegular failed for id=$gameId")
            null
        }

        override suspend fun getPriceHistory(gameId: String): List<PriceHistory> = try {
            // Pedimos `since` bem antigo (2010-01-01) para cobrir o histórico ATL completo —
            // o AllTimeLowCard usa essa série única como fonte para as 3 linhas (Todos os
            // tempos / Último ano / Últimos 3 meses), uniformizando a mecânica.
            // ITAD aceita o range arbitrário e devolve tudo que tem (jogos antigos retornam
            // centenas de datapoints). Default da API é só ~3 meses, então o `since` é
            // necessário. Formato: ISO-8601 sem fracionários (API rejeita microsegundos).
            val since = "2010-01-01T00:00:00Z"
            val response = itadApiService.getPriceHistory(id = gameId, since = since)
            val disabledStores = runCatching { userPreferences.getDisabledStores().first() }.getOrDefault(emptySet())
            // País BR → esperamos preços em BRL. Entradas em outras moedas (USD, EUR) são
            // ignoradas para evitar comparação aritmética entre moedas diferentes.
            with(ItadMapper) {
                response
                    .toPriceHistoryList(expectedCurrency = "BRL")
                    .filter { isStoreNameAllowed(it.storeName, disabledStores) }
            }
        } catch (e: Exception) {
            Timber.e(e, "getPriceHistory failed for id=$gameId")
            emptyList()
        }

        override suspend fun getSubscriptions(gameId: String): List<GameSubscription> = try {
            itadApiService
                .getSubscriptions(ids = listOf(gameId))
                .firstOrNull { it.id == gameId }
                ?.subs
                ?.map { sub ->
                    GameSubscription(
                        id = sub.id,
                        name = sub.name,
                        leaving = parseIsoInstantMillis(sub.leaving).takeIf { it > 0 },
                    )
                } ?: emptyList()
        } catch (e: Exception) {
            Timber.e(e, "getSubscriptions failed for id=$gameId")
            emptyList()
        }

        override suspend fun getBundles(gameId: String): List<GameBundle> = try {
            itadApiService
                .getBundles(id = gameId)
                .filter { it.expiry == null || parseIsoInstantMillis(it.expiry) > clock.millis() }
                .map { bundle ->
                    val gameCount =
                        bundle.counts?.games
                            ?: bundle.tiers.sumOf { it.games.size }
                    // Filtra tiers em moeda BRL antes de extrair amounts — Humble Bundle e similares
                    // ocasionalmente retornam preços em USD para alguns países sem cobertura BRL,
                    // e exibir esses valores como `R$ X` resultaria em ofertas fantasma muito baratas.
                    val lowestPrice =
                        bundle.tiers
                            .filter { tier -> tier.games.any { it.id == gameId } }
                            .filter { it.price?.currency.isExpectedCurrency() }
                            .mapNotNull { it.price?.amount }
                            .minOrNull()
                    GameBundle(
                        id = bundle.id,
                        title = bundle.title,
                        storeName = bundle.page.name,
                        url = bundle.url,
                        expiry = bundle.expiry?.let { parseIsoInstantMillis(it).takeIf { t -> t > 0 } },
                        gameCount = gameCount,
                        lowestTierPrice = lowestPrice,
                    )
                }
        } catch (e: Exception) {
            Timber.e(e, "getBundles failed for id=$gameId")
            emptyList()
        }

        override suspend fun getSteamUserReviews(steamAppId: Int): SteamUserReviews? = supervisorScope {
            // supervisorScope isola as duas chamadas: falha de uma não cancela a outra.
            val globalDeferred = async {
                runCatching {
                    steamStoreApiService
                        .getAppReviews(appId = steamAppId, language = "all")
                        .takeIf { it.success == 1 }
                        ?.querySummary
                }.getOrNull()
            }
            val ptBrDeferred = async {
                runCatching {
                    steamStoreApiService
                        .getAppReviews(appId = steamAppId, language = "brazilian")
                        .takeIf { it.success == 1 }
                        ?.querySummary
                }.getOrNull()
            }
            val global = globalDeferred.await()
            val ptBr = ptBrDeferred.await()
            if (global == null || global.totalReviews == 0) return@supervisorScope null

            val globalPercent = (global.totalPositive.toFloat() / global.totalReviews * 100).toInt()
            val ptBrPercent = ptBr
                ?.takeIf { it.totalReviews > 0 }
                ?.let { (it.totalPositive.toFloat() / it.totalReviews * 100).toInt() }

            SteamUserReviews(
                globalReviewScore = global.reviewScore,
                globalPositivePercent = globalPercent,
                globalTotal = global.totalReviews,
                ptBrReviewScore = ptBr?.takeIf { it.totalReviews > 0 }?.reviewScore,
                ptBrPositivePercent = ptBrPercent,
                ptBrTotal = ptBr?.takeIf { it.totalReviews > 0 }?.totalReviews,
            )
        }

        override suspend fun getSteamAchievements(steamAppId: Int): SteamAchievements? {
            // Primário: IPlayerService/GetGameAchievements/v1/ — sem API key, inclui
            // descrições de conquistas ocultas, nomes localizados, ícones e percentagem.
            val primary = runCatching {
                steamApiService.getGameAchievements(appId = steamAppId)
            }.getOrNull()

            val primaryItems = primary?.response?.achievements.orEmpty()
            if (primaryItems.isNotEmpty()) {
                return SteamAchievements(
                    primaryItems
                        .map { a ->
                            SteamAchievement(
                                apiName = a.internalName,
                                displayName = a.localizedName.ifEmpty { a.internalName },
                                description = a.localizedDesc,
                                iconUrl = "https://steamcdn-a.akamaihd.net/steamcommunity/public/images/apps/$steamAppId/${a.icon}",
                                iconGrayUrl = "https://steamcdn-a.akamaihd.net/steamcommunity/public/images/apps/$steamAppId/${a.iconGray}",
                                hidden = a.hidden,
                                globalPercent = a.playerPercentUnlocked.toFloatOrNull(),
                            )
                        }.sortedByDescending { it.globalPercent ?: -1f },
                )
            }

            return null
        }

        override suspend fun findGameIdBySteamAppId(steamAppId: Int): String? = try {
            val result = itadApiService.lookupGameByAppId(steamAppId)
            if (result.found) result.game?.id else null
        } catch (e: Exception) {
            Timber.e(e, "findGameIdBySteamAppId failed for appId=$steamAppId")
            null
        }

        // Resolve Steam shop IDs (ex.: "sub/123", "app/456") para ITAD game UUIDs.
        // Batch primeiro (uma chamada). Para os itens que ficam sem UUID — seja porque o ITAD não
        // indexa aquele Sub/App ID, seja porque o batch inteiro falhou (timeout/rate-limit) — faz
        // fallback por título exato (lookup/v1?title=), um item por vez e throttled. Sem isso, uma
        // única falha de rede zerava a seção inteira de Edições/DLCs (card que não abre + imagem do
        // app base no lugar). O teto MAX_TITLE_FALLBACKS evita uma tempestade de chamadas quando o
        // batch falha num jogo com muitas DLCs. Retorna apenas os pares resolvidos.
        private suspend fun resolveShopIdsToItadUuids(
            shopIdsWithTitle: List<Pair<String, String>>,
        ): Map<String, String> = coroutineScope {
            val batch =
                runCatching {
                    itadApiService.lookupGameIdsByShopIds(STEAM_SHOP_ID, shopIdsWithTitle.map { it.first })
                }.getOrDefault(emptyMap())

            val resolved = batch.filterValues { it != null }.mapValues { it.value!! }.toMutableMap()

            val unresolved = shopIdsWithTitle.filter { it.first !in resolved && it.second.isNotBlank() }
            if (unresolved.isNotEmpty()) {
                if (unresolved.size > MAX_TITLE_FALLBACKS) {
                    Timber.w(
                        "resolveShopIdsToItadUuids: %d IDs sem UUID via batch; fallback por título limitado a %d",
                        unresolved.size,
                        MAX_TITLE_FALLBACKS,
                    )
                }
                val semaphore = Semaphore(3)
                unresolved
                    .take(MAX_TITLE_FALLBACKS)
                    .map { (shopId, title) ->
                        async {
                            semaphore.withPermit {
                                delay(100)
                                val uuid =
                                    runCatching { itadApiService.lookupGameByTitle(title = title) }
                                        .getOrNull()
                                        ?.takeIf { it.found }
                                        ?.game
                                        ?.id
                                shopId to uuid
                            }
                        }
                    }.awaitAll()
                    .forEach { (shopId, uuid) -> if (uuid != null) resolved[shopId] = uuid }
            }
            resolved
        }

        override suspend fun getSteamPackages(gameId: String): List<SteamPackage> {
            val steamAppId = gameDao.getById(gameId)?.steamAppId ?: return emptyList()
            return try {
                // 1. Obter IDs dos pacotes Steam via appdetails
                val response = appDetails(steamAppId.toString())
                val packageIds =
                    response[steamAppId.toString()]
                        ?.takeIf { it.success }
                        ?.data
                        ?.toPackageIds()
                        ?: return emptyList()

                if (packageIds.isEmpty()) return emptyList()

                // 2. Buscar detalhes de cada pacote individualmente no Steam (não suporta batch)
                val pkgSemaphore = Semaphore(3)

                data class PkgRaw(
                    val packageId: Int,
                    val primaryAppId: Int?,
                    val name: String,
                )
                val rawPackages: List<PkgRaw> =
                    coroutineScope {
                        packageIds
                            .map { pkgId ->
                                async {
                                    pkgSemaphore.withPermit {
                                        delay(100)
                                        runCatching {
                                            val detResponse = steamStoreApiService.getPackageDetails(pkgId.toString())
                                            val det =
                                                detResponse[pkgId.toString()]?.takeIf { it.success }?.data
                                                    ?: return@runCatching null
                                            PkgRaw(
                                                packageId = pkgId,
                                                primaryAppId = det.apps.firstOrNull()?.id,
                                                name = det.name,
                                            )
                                        }.getOrNull()
                                    }
                                }
                            }.awaitAll()
                            .filterNotNull()
                            .filter { it.name.isNotBlank() }
                    }

                if (rawPackages.isEmpty()) return emptyList()

                // 3. Resolver "sub/{packageId}" → ITAD UUID (batch + fallback por título exato)
                val itadUuidMap: Map<String, String> =
                    resolveShopIdsToItadUuids(rawPackages.map { "sub/${it.packageId}" to it.name })

                // 4. Batch de preços BRL para UUIDs resolvidos — getPrices com country=BR garante moeda correta
                val resolvedIds = itadUuidMap.values.distinct()

                data class PkgItadPrice(
                    val price: Double,
                    val cut: Int,
                    val flag: String?,
                )
                val itadPriceMap: Map<String, PkgItadPrice> =
                    if (resolvedIds.isNotEmpty()) {
                        runCatching {
                            itadApiService
                                .getPrices(country = "BR", vouchers = true, ids = resolvedIds)
                                .mapNotNull { priceDto ->
                                    val best =
                                        priceDto.deals
                                            .filter { it.price.currency.isExpectedCurrency() }
                                            .minByOrNull { it.price.amount } ?: return@mapNotNull null
                                    priceDto.id to PkgItadPrice(best.price.amount, best.cut, best.flag)
                                }.toMap()
                        }.getOrDefault(emptyMap())
                    } else {
                        emptyMap()
                    }

                // 5. Montar SteamPackage — imagem do CDN ITAD via UUID
                // Nota: a GG.deals API não suporta Steam Sub IDs (apenas App IDs), e packs/edições
                // são identificados por sub IDs no Steam. Não há como obter preços keyshop corretos
                // para edições via GG.deals API sem risco de mostrar o preço do jogo base no lugar
                // da edição. Os preços ITAD via getPrices(country=BR) garantem valores em BRL.
                rawPackages.map { raw ->
                    val itadGameId = itadUuidMap["sub/${raw.packageId}"]
                    val itadEntry = itadGameId?.let { itadPriceMap[it] }
                    val imageUrl =
                        itadGameId?.let {
                            "https://assets.isthereanydeal.com/$it/banner300.jpg"
                        } ?: raw.primaryAppId?.let {
                            "https://cdn.akamai.steamstatic.com/steam/apps/$it/header.jpg"
                        }
                    SteamPackage(
                        packageId = raw.packageId,
                        name = raw.name,
                        headerImageUrl = imageUrl,
                        primaryAppId = raw.primaryAppId,
                        itadGameId = itadGameId,
                        currentPrice = itadEntry?.price,
                        lowestPrice = null,
                        discount = itadEntry?.cut ?: 0,
                        flag = itadEntry?.flag,
                        isFree = false,
                    )
                }
            } catch (e: Exception) {
                Timber.e(e, "getSteamPackages failed for id=$gameId")
                emptyList()
            }
        }

        override suspend fun getDlcs(gameId: String): List<GameDlc> {
            val steamAppId = gameDao.getById(gameId)?.steamAppId ?: return emptyList()
            return try {
                // 1. Obter lista de DLC app IDs via appdetails do jogo principal
                val gameResponse = appDetails(steamAppId.toString())
                val dlcAppIds =
                    gameResponse[steamAppId.toString()]
                        ?.takeIf { it.success }
                        ?.data
                        ?.toDlcAppIds()
                        ?: return emptyList()

                if (dlcAppIds.isEmpty()) return emptyList()

                // 2. Buscar detalhes de cada DLC individualmente
                val dlcSemaphore = Semaphore(5)
                val rawDlcs: List<GameDlc> =
                    coroutineScope {
                        dlcAppIds
                            .map { dlcId ->
                                async {
                                    dlcSemaphore.withPermit {
                                        delay(100)
                                        runCatching {
                                            val dlcResponse = appDetails(dlcId.toString())
                                            dlcResponse[dlcId.toString()]?.takeIf { it.success }?.data?.toDlc()
                                        }.getOrNull()
                                    }
                                }
                            }.awaitAll()
                            .filterNotNull()
                    }

                if (rawDlcs.isEmpty()) return emptyList()

                // 3. Resolver "app/{dlcAppId}" → ITAD UUID (batch + fallback por título exato)
                val itadUuidMap: Map<String, String> =
                    resolveShopIdsToItadUuids(rawDlcs.map { "app/${it.appId}" to it.name })

                // 4. Batch de preços BRL para UUIDs resolvidos — getPrices com country=BR garante moeda correta
                val resolvedIds = itadUuidMap.values.distinct()

                data class DlcItadPrice(
                    val price: Double,
                    val regular: Double,
                    val cut: Int,
                    val flag: String?,
                )
                val itadPriceMap: Map<String, DlcItadPrice> =
                    if (resolvedIds.isNotEmpty()) {
                        runCatching {
                            itadApiService
                                .getPrices(country = "BR", vouchers = true, ids = resolvedIds)
                                .mapNotNull { priceDto ->
                                    // Melhor preço BRL de lojas oficiais com DRM Steam explícito.
                                    // drm.isEmpty() é intencionalmente excluído para evitar que keyshops
                                    // indexadas no ITAD (que não listam DRM) vençam com preços USD sem conversão.
                                    // Preços keyshop de DLCs vêm exclusivamente do GG.deals (step 5).
                                    val best =
                                        priceDto.deals
                                            .filter { deal ->
                                                deal.price.currency.isExpectedCurrency() &&
                                                    !deal.shop.name.contains("Epic", ignoreCase = true) &&
                                                    deal.drm.any { it.name.contains("Steam", ignoreCase = true) }
                                            }.minByOrNull { it.price.amount } ?: return@mapNotNull null
                                    priceDto.id to DlcItadPrice(best.price.amount, best.regular.amount, best.cut, best.flag)
                                }.toMap()
                        }.getOrDefault(emptyMap())
                    } else {
                        emptyMap()
                    }

                // 5. Buscar preços keyshop para DLCs (GG.deals), se a chave estiver configurada
                val ignoredKeyshopIds = runCatching { userPreferences.getIgnoredKeyshopGameIds().first() }.getOrDefault(emptySet())
                val ggKey = runCatching { apiKeyDataStore.getGgDealsKey().first() }.getOrNull()
                // dlcKeyshopMap: appId → Pair(keyshopPrice, retailPrice) — apenas entradas com currency=BRL
                // GG.deals pode retornar currency=USD para DLCs não listadas no mercado keyshop BR;
                // ignorar esses casos para não exibir preço USD como se fosse BRL.
                val dlcKeyshopMap: Map<Int, Pair<Double, Double?>> =
                    if (!ggKey.isNullOrBlank()) {
                        val appIds = rawDlcs.map { it.appId }.joinToString(",")
                        runCatching {
                            ggDealsApiService
                                .getPricesBySteamAppId(ids = appIds, region = "br")
                                .data
                                .entries
                                .mapNotNull { (k, v) ->
                                    val id = k.toIntOrNull() ?: return@mapNotNull null
                                    val prices = v?.prices ?: return@mapNotNull null
                                    if (!prices.currency.isInCurrency("BRL")) return@mapNotNull null
                                    val keyshop = prices.currentKeyshops?.toDoubleOrNull() ?: return@mapNotNull null
                                    val retail = prices.currentRetail?.toDoubleOrNull()
                                    id to Pair(keyshop, retail)
                                }.toMap()
                        }.getOrDefault(emptyMap())
                    } else {
                        emptyMap()
                    }

                // 6. Montar GameDlc final com preços — usa preço keyshop se menor que o retail (mesma moeda)
                rawDlcs.map { dlc ->
                    val itadGameId = itadUuidMap["app/${dlc.appId}"]
                    val itadEntry = itadGameId?.let { itadPriceMap[it] }
                    val itadPrice = itadEntry?.price
                    val ksEntry = dlcKeyshopMap[dlc.appId]
                    val keyshopPrice = ksEntry?.first
                    val retailPrice = ksEntry?.second
                    // Compara keyshop vs retail da GG.deals (mesma moeda), não vs ITAD BRL
                    val useKeyshop =
                        keyshopPrice != null &&
                            (retailPrice == null || keyshopPrice < retailPrice) &&
                            (itadGameId == null || itadGameId !in ignoredKeyshopIds)
                    val effectivePrice = if (useKeyshop) keyshopPrice else itadPrice
                    val effectiveDiscount =
                        when {
                            useKeyshop && keyshopPrice != null -> {
                                if (retailPrice != null && retailPrice > 0) {
                                    discountPercent(keyshopPrice, retailPrice)
                                } else {
                                    itadEntry?.cut ?: 0
                                }
                            }
                            else -> itadEntry?.cut ?: 0
                        }
                    val effectiveFlag =
                        when {
                            useKeyshop -> null // sem lowestPrice disponível para comparar com keyshop
                            else -> itadEntry?.flag
                        }
                    dlc.copy(
                        itadGameId = itadGameId,
                        currentPrice = effectivePrice,
                        lowestPrice = null,
                        discount = effectiveDiscount,
                        flag = effectiveFlag,
                    )
                }
            } catch (e: Exception) {
                Timber.e(e, "getDlcs failed for id=$gameId")
                emptyList()
            }
        }

        override suspend fun getGameMedia(
            gameId: String,
            title: String,
            steamAppId: Int?,
        ): GameMedia {
            // Tentativa 1: Steam (gratuita, sem key, alta resolução)
            if (steamAppId != null) {
                val steamMedia = runCatching { fetchSteamMedia(gameId, steamAppId) }.getOrNull()
                if (steamMedia != null && (steamMedia.screenshots.isNotEmpty() || steamMedia.trailers.isNotEmpty())) {
                    Timber.d("getGameMedia id=%s via Steam appid=%d", gameId, steamAppId)
                    return steamMedia
                }
            }
            // Fallback: RAWG (só screenshots, sem trailers)
            Timber.d("getGameMedia id=%s via RAWG fallback", gameId)
            val screenshots = fetchRawgScreenshots(gameId, title)
            return GameMedia(screenshots = screenshots, trailers = emptyList())
        }

        private suspend fun fetchSteamMedia(
            gameId: String,
            steamAppId: Int,
        ): GameMedia? {
            // Busca appdetails uma vez: shortDescription (sempre) + screenshots (fallback).
            val appDetailsData: SteamAppDetailsDataDto? = runCatching {
                appDetails(steamAppId.toString(), "brazilian")
                    .get(steamAppId.toString())
                    ?.takeIf { it.success }
                    ?.data
            }.getOrNull()

            appDetailsData?.let { data ->
                val shortDesc = data.shortDescription?.takeIf { it.isNotEmpty() }
                val longDesc = data.detailedDescription?.takeIf { it.isNotEmpty() }?.trim()
                val minReqs = extractRequirementText(data.pcRequirements.extractRequirementString("minimum"))
                val recReqs = extractRequirementText(data.pcRequirements.extractRequirementString("recommended"))
                val cats = data.categories
                    .takeIf { it.isNotEmpty() }
                    ?.let { json.encodeToString(it.map { c -> SteamCategoryJson(c.id, c.description) }) }
                val achTotal = data.achievements?.total ?: 0
                val achHighlighted = data.achievements
                    ?.highlighted
                    ?.let { json.encodeToString(it.map { a -> AchievementHighlightedJson(a.name, a.path) }) }
                // Só faz a query Room e o upsert se houver algo novo a salvar.
                // Evita query desnecessária quando getGame() já populou esses campos.
                val entity = gameDao.getById(gameId)
                if (entity != null) {
                    val needsShortDesc = shortDesc != null && entity.shortDescription.isEmpty()
                    val needsLongDesc = longDesc != null && entity.description.isEmpty()
                    val needsMinReqs = minReqs != null && entity.minimumRequirements.isEmpty()
                    val needsRecReqs = recReqs != null && entity.recommendedRequirements.isEmpty()
                    val needsCats = cats != null && entity.steamCategories == "[]"
                    val needsAch = achTotal > 0 && entity.achievementsTotal == 0
                    if (needsShortDesc || needsLongDesc || needsMinReqs || needsRecReqs || needsCats || needsAch) {
                        gameDao.upsert(
                            entity.copy(
                                shortDescription = shortDesc ?: entity.shortDescription,
                                description = longDesc ?: entity.description,
                                minimumRequirements = minReqs ?: entity.minimumRequirements,
                                recommendedRequirements = recReqs ?: entity.recommendedRequirements,
                                steamCategories = cats ?: entity.steamCategories,
                                achievementsTotal = if (needsAch) achTotal else entity.achievementsTotal,
                                achievementsHighlighted =
                                    if (needsAch && achHighlighted != null) achHighlighted else entity.achievementsHighlighted,
                            ),
                        )
                    }
                }
            }

            // Estratégia: busca a página da loja primeiro — ela contém trailers DASH/HLS
            // (a API appdetails parou de retornar URLs de vídeo para jogos mais novos)
            val storeMedia = runCatching { fetchSteamStorePage(gameId, steamAppId) }.getOrNull()
            if (storeMedia != null && (storeMedia.screenshots.isNotEmpty() || storeMedia.trailers.isNotEmpty())) {
                Timber.d(
                    "fetchSteamMedia appId=%d via StorePage screenshots=%d trailers=%d",
                    steamAppId,
                    storeMedia.screenshots.size,
                    storeMedia.trailers.size,
                )
                return storeMedia
            }
            // Fallback: screenshots do appdetails já buscado acima (sem nova requisição)
            if (appDetailsData != null) {
                return runCatching { fetchSteamAppDetailsScreenshotsFromData(gameId, steamAppId, appDetailsData) }.getOrNull()
            }
            return runCatching { fetchSteamAppDetailsScreenshots(gameId, steamAppId) }.getOrNull()
        }

        private suspend fun fetchSteamStorePage(
            gameId: String,
            steamAppId: Int,
        ): GameMedia? {
            val responseBody = steamStoreApiService.getAppStorePage(steamAppId)
            val html = responseBody.use { body ->
                val source = body.source()
                source.request(STORE_PAGE_MAX_BYTES.toLong())
                val available = minOf(STORE_PAGE_MAX_BYTES.toLong(), source.buffer.size)
                source.buffer.readUtf8(available)
            }

            // O div gamehighlight_desktopcarousel tem data-props com trailers e screenshots
            val regex = Regex("""gamehighlight_desktopcarousel[^>]*data-props="([^"]+)"""")
            val rawProps = regex.find(html)?.groupValues?.getOrNull(1) ?: run {
                Timber.d("fetchSteamStorePage: carousel não encontrado para appId=%d", steamAppId)
                return null
            }

            val jsonStr = rawProps
                .replace("&quot;", "\"")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("\\/", "/")

            val props = runCatching {
                json.parseToJsonElement(jsonStr).jsonObject
            }.getOrNull() ?: return null

            // Screenshots: campo `full` = 1920x1080, primeiros 8 (ordem da loja)
            val screenshots = props["screenshots"]
                ?.jsonArray
                ?.take(8)
                ?.mapNotNull { it.jsonObject["full"]?.jsonPrimitive?.contentOrNull }
                ?: emptyList()

            // Trailers: dashManifests[last] = DASH h264 (.mpd), suportado pelo ExoPlayer
            val trailers = props["trailers"]
                ?.jsonArray
                ?.mapNotNull { t ->
                    val obj = t.jsonObject
                    val dashUrl = obj["dashManifests"]
                        ?.jsonArray
                        ?.lastOrNull()
                        ?.jsonPrimitive
                        ?.contentOrNull
                        ?: return@mapNotNull null
                    val thumbnail = obj["thumbnail"]?.jsonPrimitive?.contentOrNull
                        ?: return@mapNotNull null
                    val title = obj["title"]?.jsonPrimitive?.contentOrNull ?: ""
                    GameTrailer(name = title, thumbnailUrl = thumbnail, mp4Url = dashUrl)
                }?.take(2)
                ?: emptyList()

            Timber.d("fetchSteamStorePage appId=%d screenshots=%d trailers=%d", steamAppId, screenshots.size, trailers.size)

            if (screenshots.isEmpty() && trailers.isEmpty()) return null

            val entity = gameDao.getById(gameId)
            if (entity != null) {
                gameDao.upsert(
                    entity.copy(
                        screenshotUrls = json.encodeToString(screenshots),
                        trailers = json.encodeToString(trailers.map { it.toJson() }),
                    ),
                )
            }
            return GameMedia(screenshots = screenshots, trailers = trailers)
        }

        private suspend fun fetchSteamAppDetailsScreenshots(
            gameId: String,
            steamAppId: Int,
        ): GameMedia? {
            val response = appDetails(steamAppId.toString())
            val data = response[steamAppId.toString()]?.takeIf { it.success }?.data ?: return null
            return fetchSteamAppDetailsScreenshotsFromData(gameId, steamAppId, data)
        }

        private suspend fun fetchSteamAppDetailsScreenshotsFromData(
            gameId: String,
            steamAppId: Int,
            data: SteamAppDetailsDataDto,
        ): GameMedia? {
            val screenshots = data.screenshots
                .sortedByDescending { it.id }
                .take(8)
                .map { it.pathFull }
            if (screenshots.isEmpty()) return null
            val entity = gameDao.getById(gameId)
            if (entity != null) {
                gameDao.upsert(entity.copy(screenshotUrls = json.encodeToString(screenshots)))
            }
            Timber.d("fetchSteamAppDetailsScreenshots appId=%d screenshots=%d", steamAppId, screenshots.size)
            return GameMedia(screenshots = screenshots, trailers = emptyList())
        }

        private suspend fun fetchRawgScreenshots(
            gameId: String,
            title: String,
        ): List<String> {
            return try {
                val rawgKey = try {
                    apiKeyDataStore.getRawgKey().first()
                } catch (_: java.io.IOException) {
                    null
                } ?: return emptyList()
                val entity = gameDao.getById(gameId)
                val rawgId =
                    entity?.rawgId ?: run {
                        val results = rawgApiService.searchGames(search = title, pageSize = 1, key = rawgKey)
                        val firstResult = results.results.firstOrNull()
                        firstResult?.id?.also { foundId ->
                            if (entity != null) {
                                val rawgDate = if (entity.releaseDate == null) {
                                    firstResult.released?.let { parseItadReleaseDate(it) }
                                } else {
                                    null
                                }
                                gameDao.upsert(entity.copy(rawgId = foundId, releaseDate = rawgDate ?: entity.releaseDate))
                            }
                        }
                    } ?: return emptyList()
                val screenshots = rawgApiService.getScreenshots(id = rawgId, key = rawgKey).results.map { it.image }
                val entity2 = gameDao.getById(gameId)
                if (entity2 != null && screenshots.isNotEmpty()) {
                    gameDao.upsert(entity2.copy(screenshotUrls = json.encodeToString(screenshots)))
                }
                screenshots
            } catch (e: Exception) {
                Timber.e(e, "fetchRawgScreenshots failed for id=$gameId")
                emptyList()
            }
        }

        override fun getDeals(filter: DealsFilter): Flow<PagingData<Deal>> = Pager(
            config = PagingConfig(pageSize = 20, prefetchDistance = 5, maxSize = 200, enablePlaceholders = false),
            pagingSourceFactory = {
                if (filter.sortBy == "trending") {
                    PopularDealsPagingSource(
                        itadApiService = itadApiService,
                        filter = filter,
                        gameDao = gameDao,
                        ggDealsApiService = ggDealsApiService,
                        apiKeyDataStore = apiKeyDataStore,
                        userPreferencesDataStore = userPreferences,
                    )
                } else {
                    DealsPagingSource(
                        itadApiService = itadApiService,
                        filter = filter,
                        ggDealsApiService = ggDealsApiService,
                        gameDao = gameDao,
                        apiKeyDataStore = apiKeyDataStore,
                        userPreferencesDataStore = userPreferences,
                    )
                }
            },
        ).flow

        override suspend fun getTopDeals(
            limit: Int,
            offset: Int,
        ): List<Deal> {
            if (offset == 0) {
                val cached = dealDao.getTopDeals(limit)
                if (cached.isNotEmpty() && !isCacheExpired(cached.first().cachedAt, DEALS_TTL_MS)) {
                    return cached.map { it.toDomain() }
                }
            }
            val disabledStores = runCatching { userPreferences.getDisabledStores().first() }.getOrDefault(emptySet())
            return try {
                val response = itadApiService.getDeals(offset = offset, limit = limit, sort = "trending")
                val deals =
                    with(ItadMapper) {
                        response.list
                            .filter { it.isSteamNonEpic(disabledStores) }
                            .take(limit)
                            .map { it.toDomain() }
                    }
                val enriched = enrichDealsWithVoucherAtl(enrichDealsWithKeyshopPrice(enrichDealsWithCovers(deals)))
                if (offset == 0) dealDao.upsertAll(enriched.map { it.toEntity() })
                enriched
            } catch (e: Exception) {
                Timber.e(e, "getTopDeals failed")
                if (offset == 0) dealDao.getTopDeals(limit).map { it.toDomain() } else emptyList()
            }
        }

        override suspend fun getNewestDeals(
            limit: Int,
            offset: Int,
        ): List<Deal> {
            val disabledStores = runCatching { userPreferences.getDisabledStores().first() }.getOrDefault(emptySet())
            // API has no time-based sort, fetch extra deals and sort by timestamp client-side
            val response = itadApiService.getDeals(offset = offset, limit = limit * 3)
            val deals =
                with(ItadMapper) {
                    response.list
                        .filter {
                            val priceCurrency = it.deal.price.currency
                            priceCurrency.isExpectedCurrency() && it.isSteamNonEpic(disabledStores)
                        }.sortedByDescending { it.deal.timestamp }
                        .take(limit)
                        .map { it.toDomain() }
                }
            return enrichDealsWithVoucherAtl(enrichDealsWithKeyshopPrice(enrichDealsWithCovers(deals)))
        }

        override suspend fun getLowestPriceDeals(
            limit: Int,
            offset: Int,
        ): List<Deal> {
            val disabledStores = runCatching { userPreferences.getDisabledStores().first() }.getOrDefault(emptySet())
            val response = itadApiService.getDeals(offset = offset, limit = limit, sort = "price")
            val deals =
                with(ItadMapper) {
                    response.list
                        .filter {
                            val priceCurrency = it.deal.price.currency
                            it.deal.price.amount > 0 &&
                                priceCurrency.isExpectedCurrency() &&
                                it.isSteamNonEpic(disabledStores)
                        }.take(limit)
                        .map { it.toDomain() }
                }
            return enrichDealsWithVoucherAtl(enrichDealsWithKeyshopPrice(enrichDealsWithCovers(deals)))
        }

        override suspend fun getAllTimeLowDeals(
            limit: Int,
            offset: Int,
        ): List<Deal> {
            if (offset == 0) {
                val cached = dealDao.getAllTimeLowDeals(limit)
                if (cached.isNotEmpty() && !isCacheExpired(cached.first().cachedAt, DEALS_TTL_MS)) {
                    return cached.map { it.toDomain() }
                }
            }
            val disabledStores = runCatching { userPreferences.getDisabledStores().first() }.getOrDefault(emptySet())
            return try {
                val response = itadApiService.getDeals(offset = offset, limit = limit, sort = "-cut")
                val deals =
                    with(ItadMapper) {
                        response.list
                            .filter {
                                val priceCurrency = it.deal.price.currency
                                it.deal.cut >= 50 &&
                                    priceCurrency.isExpectedCurrency() &&
                                    it.isSteamNonEpic(disabledStores)
                            }.take(limit)
                            .map { it.toDomain() }
                    }
                val enriched = enrichDealsWithVoucherAtl(enrichDealsWithKeyshopPrice(enrichDealsWithCovers(deals)))
                if (offset == 0) dealDao.upsertAll(enriched.map { it.toEntity() })
                enriched
            } catch (e: Exception) {
                Timber.e(e, "getAllTimeLowDeals failed")
                if (offset == 0) dealDao.getAllTimeLowDeals(limit).map { it.toDomain() } else emptyList()
            }
        }

        override suspend fun getPopularDeals(
            limit: Int,
            offset: Int,
        ): List<Deal> {
            // 1. Fetch most popular games (fetch extra to have enough after filtering)
            val popular = itadApiService.getMostPopular(offset = offset * 5, limit = limit * 5)
            if (popular.isEmpty()) return emptyList()

            // Build rank lookup: gameId -> position
            val rankMap = popular.associate { it.id to it.position }
            val titleMap = popular.associate { it.id to it.title }
            val ids = popular.map { it.id }

            // 2. Fetch prices with deals=true and vouchers=true
            val pricesWithDeals = itadApiService.getPrices(deals = true, vouchers = true, ids = ids)

            val disabledStores = runCatching { userPreferences.getDisabledStores().first() }.getOrDefault(emptySet())

            // 3. Convert to Deal domain objects, sorted by rank
            val deals =
                pricesWithDeals
                    .filter { it.deals.isNotEmpty() }
                    .mapNotNull { priceDto ->
                        val bestDeal =
                            priceDto.deals
                                .filter { d ->
                                    val shopOk = isShopAllowed(
                                        shopName = d.shop.name,
                                        drmName = d.drm.joinToString(", ") { it.name },
                                        disabledStores = disabledStores,
                                    )
                                    shopOk && d.price.currency.isExpectedCurrency()
                                }.minByOrNull { it.price.amount } ?: return@mapNotNull null
                        Deal(
                            id = priceDto.id,
                            gameId = priceDto.id,
                            title = titleMap[priceDto.id] ?: "",
                            coverUrl = null,
                            salePrice = bestDeal.price.amount,
                            normalPrice = bestDeal.regular.amount,
                            savings = bestDeal.cut,
                            storeName = bestDeal.shop.name,
                            storeId = bestDeal.shop.id.toString(),
                            dealUrl = bestDeal.url,
                            isAllTimeLow = bestDeal.flag == ItadFlag.HISTORICAL_LOW,
                            isFree = isFreeOffer(bestDeal.price.amount, bestDeal.cut),
                            isHotDeal = bestDeal.flag == ItadFlag.NEW_HISTORICAL_LOW,
                            lastChange = parseIsoInstantMillis(bestDeal.timestamp),
                            currency = bestDeal.price.currency,
                            rank = rankMap[priceDto.id] ?: Int.MAX_VALUE,
                            voucher = bestDeal.voucher?.takeIf { it.isNotBlank() },
                        )
                    }.sortedBy { it.rank }

            // Sem take(limit): cada página da Home busca um lote contíguo de limit*5 populares
            // (offset*5). Cortar o resultado em limit descartava os demais deals do lote para sempre.
            return enrichDealsWithVoucherAtl(enrichDealsWithKeyshopPrice(enrichDealsWithCovers(deals)))
        }

        override suspend fun getFreeGames(): List<Deal> {
            val epicGames =
                with(EpicMapper) {
                    epicService
                        .getFreeGames()
                        .data
                        ?.catalog
                        ?.searchStore
                        ?.elements
                        ?.filter { it.isCurrentlyFree() }
                        ?.map { it.toDomain() }
                        ?: emptyList()
                }

            val gamerPower =
                runCatching {
                    with(GamerPowerMapper) {
                        gamerPowerService
                            .getGiveaways(type = "game")
                            .filter { it.status == "Active" }
                            .take(10)
                            .map { it.toDomain() }
                    }
                }.getOrDefault(emptyList())

            return epicGames + gamerPower
        }

        override suspend fun getF2PGames(): List<Game> = with(FreeToGameMapper) {
            f2pService
                .getGames(sortBy = "popularity")
                .take(20)
                .map { it.toDomain() }
        }

        override suspend fun getStores(): List<Store> {
            val disabledStores = runCatching { userPreferences.getDisabledStores().first() }.getOrDefault(emptySet())
            val rawStores = getRawStoresCached()
            return rawStores.filter { isStoreNameAllowed(it.name, disabledStores) }
        }

        private suspend fun getRawStoresCached(): List<Store> {
            val now = clock.millis()
            // Leitura sem lock (fast-path): se cache é válido, retorna imediatamente.
            cachedStoresRaw?.let { (stores, cachedAt) ->
                if (now - cachedAt < GAME_TTL_MS) return stores
            }
            // Adquire lock antes de fazer fetch: evita que múltiplos coroutines concorrentes
            // em cache-miss façam N requisições simultâneas à API (request stampede).
            return storesMutex.withLock {
                cachedStoresRaw?.let { (stores, cachedAt) ->
                    if (now - cachedAt < GAME_TTL_MS) return@withLock stores
                }
                try {
                    val stores =
                        with(ItadMapper) {
                            itadApiService.getShops().map { it.toDomain() }
                        }
                    cachedStoresRaw = stores to now
                    stores
                } catch (e: Exception) {
                    Timber.e(e, "getStores failed")
                    cachedStoresRaw?.first ?: emptyList()
                }
            }
        }

        override suspend fun getCoupons(): List<StoreCoupons> {
            return try {
                // 1. Cast a wide net: 4 sources in parallel
                data class Sources(
                    val pop1: List<com.dealhunter.app.core.network.dto.itad.ItadPopularGameDto>,
                    val pop2: List<com.dealhunter.app.core.network.dto.itad.ItadPopularGameDto>,
                    val trending: com.dealhunter.app.core.network.dto.itad.ItadDealsResponseDto,
                    val bestCuts: com.dealhunter.app.core.network.dto.itad.ItadDealsResponseDto,
                    val voucherDeals: com.dealhunter.app.core.network.dto.itad.ItadDealsResponseDto,
                )
                val src =
                    coroutineScope {
                        val d1 = async { itadApiService.getMostPopular(offset = 0, limit = 100) }
                        val d2 = async { itadApiService.getMostPopular(offset = 100, limit = 100) }
                        val d3 = async { itadApiService.getDeals(offset = 0, limit = 200, sort = "trending") }
                        val d4 = async { itadApiService.getDeals(offset = 0, limit = 200, sort = "-cut") }
                        val d5 = async { itadApiService.getDeals(offset = 0, limit = 200, vouchers = true) }
                        Sources(d1.await(), d2.await(), d3.await(), d4.await(), d5.await())
                    }
                val popularTitleMap = (src.pop1 + src.pop2).associate { it.id to it.title }
                val dealsTitleMap = (src.trending.list + src.bestCuts.list + src.voucherDeals.list).associate { it.id to it.title }
                val titleMap = dealsTitleMap + popularTitleMap // popular takes precedence
                val ids = (popularTitleMap.keys + dealsTitleMap.keys).distinct()
                if (ids.isEmpty()) return emptyList()

                // 2. Fetch prices with vouchers=true in chunks
                val prices =
                    coroutineScope {
                        ids
                            .chunked(50)
                            .map { chunk ->
                                async { itadApiService.getPrices(deals = true, vouchers = true, ids = chunk) }
                            }.flatMap { it.await() }
                    }

                // 3. Collect deal items with a voucher code
                data class VoucherEntry(
                    val gameId: String,
                    val gameTitle: String,
                    val shopId: Int,
                    val shopName: String,
                    val voucher: String,
                    val cut: Int,
                    val priceAmount: Double,
                    val currency: String,
                    val url: String,
                )

                val entries =
                    prices.flatMap { priceDto ->
                        priceDto.deals
                            .filter { !it.voucher.isNullOrBlank() }
                            .map { deal ->
                                VoucherEntry(
                                    gameId = priceDto.id,
                                    gameTitle = titleMap[priceDto.id] ?: "",
                                    shopId = deal.shop.id,
                                    shopName = deal.shop.name,
                                    voucher = deal.voucher.orEmpty(),
                                    cut = deal.cut,
                                    priceAmount = deal.price.amount,
                                    currency = deal.price.currency,
                                    url = deal.url,
                                )
                            }
                    }

                // 4. Group by store, then deduplicate by voucher code (one entry per unique code)
                entries
                    .groupBy { it.shopId }
                    .map { (_, shopEntries) ->
                        val first = shopEntries.first()
                        val store =
                            Store(
                                id = first.shopId.toString(),
                                name = first.shopName,
                                logoUrl = "",
                                color = 0xFF00E5C8L,
                            )
                        // Each unique code → best-discount representative + how many games use it
                        val coupons =
                            shopEntries
                                .groupBy { it.voucher }
                                .mapNotNull { (code, codeEntries) ->
                                    val best = codeEntries.maxByOrNull { it.cut } ?: return@mapNotNull null
                                    Coupon(
                                        code = code,
                                        gameTitle = best.gameTitle,
                                        gameId = best.gameId,
                                        discountPct = best.cut,
                                        priceAmount = best.priceAmount,
                                        currency = best.currency,
                                        dealUrl = best.url,
                                        gamesCount = codeEntries.map { it.gameId }.distinct().size,
                                    )
                                }.sortedByDescending { it.discountPct }
                        StoreCoupons(store = store, coupons = coupons)
                    }.filter { it.coupons.isNotEmpty() }
                    .sortedByDescending { it.coupons.maxOf { c -> c.discountPct } }
            } catch (e: Exception) {
                Timber.e(e, "getCoupons failed")
                emptyList()
            }
        }

        override suspend fun getKeyshopPrice(steamAppId: Int): KeyshopPrice? = runCatching {
            val response = ggDealsApiService.getPricesBySteamAppId(ids = steamAppId.toString(), region = "br")
            val dto = response.data[steamAppId.toString()] ?: return@runCatching null
            dto.toKeyshopPrice()
        }.getOrElse { e ->
            Timber.w(e, "getKeyshopPrice failed for steamAppId=$steamAppId")
            null
        }

        override suspend fun getKeyshopPricesBatch(gameIds: List<String>): Map<String, KeyshopPrice> {
            val ggDealsKey = apiKeyDataStore.getGgDealsKey().first()
            if (ggDealsKey.isNullOrBlank()) return emptyMap()

            // Resolve steamAppId from DB cache for each ITAD gameId
            val steamAppIdToGameId = mutableMapOf<Int, String>()
            val missingGameIds = mutableListOf<String>()
            val cached = cachedGamesById(gameIds)
            for (gameId in gameIds) {
                val steamAppId = cached[gameId]?.steamAppId
                if (steamAppId != null) {
                    steamAppIdToGameId[steamAppId] = gameId
                } else {
                    missingGameIds.add(gameId)
                }
            }

            // Fetch steamAppId via ITAD for games not in DB cache
            val infoLimit = Semaphore(GAME_INFO_PARALLELISM)
            val resolved =
                coroutineScope {
                    missingGameIds
                        .map { gameId ->
                            async {
                                infoLimit.withPermit {
                                    val info = runCatching { itadApiService.getGameInfo(gameId) }.getOrNull()
                                    val appId = info?.let { it.appid ?: DelistedSteamAppIds.lookup(it.title) }
                                    appId?.let { gameId to it }
                                }
                            }
                        }.awaitAll()
                        .filterNotNull()
                }
            for ((gameId, appId) in resolved) {
                steamAppIdToGameId[appId] = gameId
                runCatching { gameDao.updateSteamAppIdIfMissing(gameId, appId) }
            }

            if (steamAppIdToGameId.isEmpty()) return emptyMap()

            val keyshopData =
                runCatching {
                    ggDealsApiService
                        .getPricesBySteamAppId(
                            ids = steamAppIdToGameId.keys.joinToString(","),
                            region = "br",
                        ).data
                }.getOrElse { e ->
                    Timber.w(e, "getKeyshopPricesBatch: GG.deals fetch failed")
                    return emptyMap()
                }

            val result = mutableMapOf<String, KeyshopPrice>()
            for ((steamAppId, gameId) in steamAppIdToGameId) {
                val keyshopPrice = keyshopData[steamAppId.toString()]?.toKeyshopPrice() ?: continue
                result[gameId] = keyshopPrice
            }
            return result
        }

        override suspend fun getSteamSaleBannerUrls(): List<String> = runCatching {
            fetchFrontpageBanners()
        }.getOrElse { e ->
            Timber.w(e, "getSteamSaleBannerUrls failed")
            emptyList()
        }

        // O banner do evento atual é obtido extraindo a URL de clusters/frontpage
        // do HTML da home page da Steam Store (único acesso público disponível).
        // Limitamos a leitura a FRONTPAGE_HTML_MAX_BYTES porque a página pode chegar a
        // 1-2 MB e materializar tudo em memória estressa o heap em devices low-end. O
        // banner alvo aparece sempre no topo do HTML, dentro dos primeiros ~512 KB.
        private suspend fun fetchFrontpageBanners(): List<String> = runCatching {
            val responseBody = steamStoreApiService.getStoreFrontpage()
            val html =
                responseBody.use { body ->
                    val source = body.source()
                    source.request(FRONTPAGE_HTML_MAX_BYTES.toLong())
                    val available = minOf(FRONTPAGE_HTML_MAX_BYTES.toLong(), source.buffer.size)
                    source.buffer.readUtf8(available)
                }
            val regex = Regex("""url\(\s*['"]?(https://[^'")\s]+/clusters/frontpage/[^'")\s]+\.(?:jpg|png|webp)[^'")\s]*)""")
            val result =
                regex
                    .findAll(html)
                    .map { it.groupValues[1] }
                    .filter { it.contains("page_bg_mobile") }
                    .distinct()
                    .toList()
            Timber.d("fetchFrontpageBanners: %d banners (lidos %d bytes do HTML)", result.size, html.length)
            result
        }.getOrElse { e ->
            Timber.w(e, "fetchFrontpageBanners falhou")
            emptyList()
        }

        /**
         * For deals missing a cover image, check the local DB cache first,
         * then fetch from ITAD (limited to [MAX_COVER_ENRICHMENTS] per batch,
         * with concurrency capped by [coverSemaphore] to avoid rate limiting).
         */
        private suspend fun enrichDealsWithCovers(deals: List<Deal>): List<Deal> {
            val missing = deals.filter { it.coverUrl.isNullOrBlank() }
            if (missing.isEmpty()) return deals

            // 1. Try to resolve covers from local DB cache (no network)
            val cachedCovers = mutableMapOf<String, String>()
            val cachedGames = cachedGamesById(missing.map { it.id })
            for (deal in missing) {
                val cachedCover = cachedGames[deal.id]?.coverUrl
                if (!cachedCover.isNullOrBlank()) {
                    cachedCovers[deal.id] = cachedCover
                }
            }

            // 2. For remaining, fetch from API (capped to avoid rate limits)
            val stillMissing =
                missing
                    .filter { it.id !in cachedCovers }
                    .take(MAX_COVER_ENRICHMENTS)

            val fetchedCovers =
                coroutineScope {
                    stillMissing
                        .map { deal ->
                            async {
                                coverSemaphore.withPermit {
                                    try {
                                        val info = itadApiService.getGameInfo(deal.id)
                                        val coverUrl =
                                            info.assets?.banner600
                                                ?: info.assets?.banner400
                                                ?: info.assets?.banner300
                                                ?: info.assets?.banner145
                                                ?: info.assets?.boxart
                                                ?: info.appid?.let { "https://cdn.akamai.steamstatic.com/steam/apps/$it/header.jpg" }
                                        if (coverUrl != null) {
                                            gameDao.upsert(
                                                GameEntity(
                                                    id = deal.id,
                                                    title = deal.title,
                                                    coverUrl = coverUrl,
                                                    steamAppId = info.appid ?: DelistedSteamAppIds.lookup(info.title),
                                                    // cachedAt=0 → entidade parcial, força getGameInfo()
                                                    // completo quando o usuário abre o detalhe do jogo.
                                                    cachedAt = 0L,
                                                ),
                                            )
                                        }
                                        deal.id to coverUrl
                                    } catch (e: Exception) {
                                        Timber.d(e, "Could not enrich cover for deal=${deal.id}")
                                        deal.id to null
                                    }
                                }
                            }
                        }.awaitAll()
                        .toMap()
                }

            val allCovers = cachedCovers + fetchedCovers.mapNotNull { (k, v) -> v?.let { k to it } }.toMap()

            return deals.map { deal ->
                val cover = allCovers[deal.id]
                if (cover != null) deal.copy(coverUrl = cover) else deal
            }
        }

        // ── Helpers ───────────────────────────────────────────────────────────────

        // Delega para isShopAllowed centralizado em StoreFilterUtil.
        private fun ItadDealDto.isSteamNonEpic(disabledStores: Set<String> = emptySet()): Boolean = isShopAllowed(
            shopName = deal.shop.name,
            drmName = deal.drm.joinToString(", ") { it.name },
            disabledStores = disabledStores,
        )

        private fun isCacheExpired(
            cachedAt: Long,
            ttlMs: Long,
        ): Boolean = clock.millis() - cachedAt > ttlMs

        /**
         * Enriquece deals com informação de ATL considerando preço com voucher.
         * Se o preço atual (já com voucher) <= menor preço histórico, marca isAllTimeLow/isHotDeal.
         */
        private suspend fun enrichDealsWithVoucherAtl(deals: List<Deal>): List<Deal> {
            if (deals.isEmpty()) return deals
            val ids = deals.map { it.gameId }.distinct()
            val historyLows =
                try {
                    ids
                        .chunked(50)
                        .flatMap { chunk ->
                            itadApiService.getHistoryLow(ids = chunk)
                        }.associate { it.id to it.low }
                } catch (e: Exception) {
                    Timber.w(e, "enrichDealsWithVoucherAtl: falha ao buscar historyLow")
                    return deals
                }
            return deals.map { deal ->
                val low = historyLows[deal.gameId] ?: return@map deal
                // Só compara aritmética se ambos os preços estão na mesma moeda.
                if (!low.price.currency.isExpectedCurrency() || !deal.currency.isExpectedCurrency()) {
                    return@map deal
                }
                deal.withHistoryLow(low.price.amount)
            }
        }

        /** Jogos do Room por id, numa só consulta (em blocos, por causa do limite de variáveis do SQLite). */
        private suspend fun cachedGamesById(ids: Collection<String>): Map<String, GameEntity> = runCatching {
            ids
                .distinct()
                .chunked(ROOM_IN_CHUNK)
                .flatMap { gameDao.getByIds(it) }
                .associateBy { it.id }
        }.getOrDefault(emptyMap())

        private suspend fun enrichDealsWithKeyshopPrice(deals: List<Deal>): List<Deal> {
            val keyshopEnabled = runCatching { userPreferences.getKeyshopEnabled().first() }.getOrDefault(true)
            if (!keyshopEnabled) return deals

            val ggDealsKey = apiKeyDataStore.getGgDealsKey().first()
            if (ggDealsKey.isNullOrBlank()) return deals

            val ignoredIds = runCatching { userPreferences.getIgnoredKeyshopGameIds().first() }.getOrDefault(emptySet())

            // Resolve steamAppId for each deal via Room cache
            val steamAppIdToDealId = mutableMapOf<Int, String>()
            val cachedGames = cachedGamesById(deals.filter { it.id !in ignoredIds }.map { it.id })
            for (deal in deals) {
                if (deal.id in ignoredIds) continue
                val steamAppId = cachedGames[deal.id]?.steamAppId ?: continue
                steamAppIdToDealId[steamAppId] = deal.id
            }
            if (steamAppIdToDealId.isEmpty()) return deals

            val keyshopData =
                runCatching {
                    ggDealsApiService
                        .getPricesBySteamAppId(
                            ids = steamAppIdToDealId.keys.joinToString(","),
                            region = "br",
                        ).data
                }.getOrElse { e ->
                    Timber.w(e, "enrichDealsWithKeyshopPrice: GG.deals fetch failed")
                    return deals
                }

            return deals.map { deal ->
                if (deal.id in ignoredIds) return@map deal
                val steamAppId = cachedGames[deal.id]?.steamAppId ?: return@map deal
                // GG.deals pode retornar `currency = "USD"` quando o jogo não tem cobertura no
                // mercado keyshop BR — mesmo guard usado em getDlcs (linha ~834). Sem isso, um
                // keyshop em US$ 20 venceria deal Steam BR R$ 50 silenciosamente.
                val ggPrices = keyshopData[steamAppId.toString()]?.prices ?: return@map deal
                if (!ggPrices.currency.isInCurrency("BRL")) return@map deal
                val keyshopPrice =
                    ggPrices.currentKeyshops?.toDoubleOrNull() ?: return@map deal
                deal.withKeyshopOffer(keyshopPrice)
            }
        }

        private fun GameEntity.toDomain(): Game = Game(
            id = id,
            title = title,
            coverUrl = coverUrl,
            developer = developer,
            publisher = publisher,
            releaseDate = releaseDate,
            genres = runCatching { json.decodeFromString<List<String>>(genres) }.getOrDefault(emptyList()),
            tags = runCatching { json.decodeFromString<List<String>>(tags) }.getOrDefault(emptyList()),
            shortDescription = shortDescription,
            description = description,
            minimumRequirements = minimumRequirements,
            recommendedRequirements = recommendedRequirements,
            criticScore = criticScore,
            criticTier = runCatching { CriticTier.valueOf(criticTier) }.getOrDefault(CriticTier.UNKNOWN),
            steamScore = steamScore,
            steamText = steamText,
            steamReviewCount = steamReviewCount,
            steamCategories = runCatching {
                json
                    .decodeFromString<List<SteamCategoryJson>>(steamCategories)
                    .map { SteamCategory(it.id, it.description) }
            }.getOrDefault(emptyList()),
            achievementsHighlight = if (achievementsTotal > 0) {
                AchievementsHighlight(
                    total = achievementsTotal,
                    highlighted = runCatching {
                        json
                            .decodeFromString<List<AchievementHighlightedJson>>(achievementsHighlighted)
                            .map { HighlightedAchievement(it.name, it.iconUrl) }
                    }.getOrDefault(emptyList()),
                )
            } else {
                null
            },
            screenshotUrls = runCatching { json.decodeFromString<List<String>>(screenshotUrls) }.getOrDefault(emptyList()),
            trailers = runCatching {
                json.decodeFromString<List<GameTrailerJson>>(trailers).map { it.toDomain() }
            }.getOrDefault(emptyList()),
            steamAppId = steamAppId,
            igdbId = igdbId,
        )

        private fun extractRequirementText(raw: String?): String? = raw
            ?.takeIf { it.isNotEmpty() }
            ?.let {
                android.text.Html
                    .fromHtml(it, android.text.Html.FROM_HTML_MODE_COMPACT)
                    .toString()
                    .trim()
            }
            // Steam inclui o nome da seção como primeira linha (ex: "Mínimos:" / "Recomendados:").
            // Remove-a para evitar repetição com o título do bloco na UI.
            ?.let { text ->
                val lines = text.lines()
                val firstLine = lines.firstOrNull()?.trim() ?: return@let text
                if (firstLine.endsWith(":") && firstLine.length < 30) {
                    lines.drop(1).joinToString("\n").trim()
                } else {
                    text
                }
            }?.takeIf { it.isNotEmpty() }

        private fun steamScoreText(score: Int): String = when {
            score >= 95 -> "Extremamente positivas" // 95–100%
            score >= 80 -> "Muito positivas" // 80–94%
            score >= 70 -> "Ligeiramente positivas" // 70–79%
            score >= 40 -> "Mistas" // 40–69%
            score >= 20 -> "Ligeiramente negativas" // 20–39%
            score >= 0 -> "Muito negativas" // 0–19%
            else -> "Sem avaliações"
        }

        // ITAD entrega releaseDate como ISO-8601 (datetime offset ou date-only).
        // Convertemos para epoch millis em UTC para persistir como INTEGER.
        private fun parseItadReleaseDate(raw: String?): Long? {
            if (raw.isNullOrBlank()) return null
            val parsed = runCatching {
                java.time.OffsetDateTime
                    .parse(raw)
                    .toInstant()
                    .toEpochMilli()
            }.recoverCatching {
                java.time.LocalDate
                    .parse(raw)
                    .atStartOfDay(java.time.ZoneOffset.UTC)
                    .toInstant()
                    .toEpochMilli()
            }.getOrNull()
            if (parsed == null) {
                Timber.w("ITAD releaseDate '%s' não pôde ser interpretado", raw)
            }
            return parsed
        }

        private fun DealEntity.toDomain(): Deal = Deal(
            id = id,
            gameId = gameId,
            title = title,
            coverUrl = coverUrl,
            salePrice = salePrice,
            normalPrice = normalPrice,
            savings = savings,
            storeName = storeName,
            storeId = storeId,
            dealUrl = dealUrl,
            isAllTimeLow = isATL,
            isFree = isFree,
            isHotDeal = isHot,
            currency = currency,
            voucher = voucher,
        )

        private fun Deal.toEntity(): DealEntity = DealEntity(
            id = id,
            gameId = gameId,
            title = title,
            coverUrl = coverUrl,
            salePrice = salePrice,
            normalPrice = normalPrice,
            savings = savings,
            storeName = storeName,
            storeId = storeId,
            dealUrl = dealUrl,
            isATL = isAllTimeLow,
            isFree = isFree,
            isHot = isHotDeal,
            currency = currency,
            voucher = voucher,
        )
    }
