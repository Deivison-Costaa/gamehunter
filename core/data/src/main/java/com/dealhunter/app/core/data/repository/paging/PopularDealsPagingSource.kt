package com.dealhunter.app.core.data.repository.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.dealhunter.app.core.data.database.dao.GameDao
import com.dealhunter.app.core.data.database.entity.GameEntity
import com.dealhunter.app.core.data.datastore.ApiKeyDataStore
import com.dealhunter.app.core.data.datastore.UserPreferencesDataStore
import com.dealhunter.app.core.data.util.isInCurrency
import com.dealhunter.app.core.data.util.isShopAllowed
import com.dealhunter.app.core.domain.model.Deal
import com.dealhunter.app.core.domain.pricing.discountPercent
import com.dealhunter.app.core.domain.repository.DealsFilter
import com.dealhunter.app.core.network.service.GgDealsApiService
import com.dealhunter.app.core.network.service.ItadApiService
import com.dealhunter.app.core.network.util.parseIsoInstantMillis
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import timber.log.Timber
import java.util.concurrent.ConcurrentHashMap

/**
 * PagingSource that uses ITAD's most-popular endpoint cross-referenced
 * with active deals to show truly popular games on sale.
 */
class PopularDealsPagingSource(
    private val itadApiService: ItadApiService,
    private val filter: DealsFilter,
    private val gameDao: GameDao,
    private val pageSize: Int = 20,
    private val ggDealsApiService: GgDealsApiService? = null,
    private val apiKeyDataStore: ApiKeyDataStore? = null,
    private val userPreferencesDataStore: UserPreferencesDataStore? = null,
) : PagingSource<Int, Deal>() {
    companion object {
        private const val POPULAR_BATCH = 50
        private const val PRICES_CHUNK = 50
        private const val MAX_COVER_ENRICHMENTS = 5

        // Lotes consecutivos de 50 populares sem nenhum deal válido antes de encerrar.
        // Com filtro de loja ou desconto alto, os primeiros lotes podem vir vazios.
        private const val MAX_EMPTY_BATCHES = 8

        // Chave: página | (lotes vazios seguidos << 20), como no DealsPagingSource.
        private fun encodeKey(
            page: Int,
            emptyCount: Int,
        ) = page or (emptyCount shl 20)

        private fun decodePage(key: Int) = key and 0xFFFFF

        private fun decodeEmptyCount(key: Int) = (key ushr 20) and 0xF
    }

    // Uma instância de PagingSource vale por uma geração da lista (o Pager cria outra a cada
    // refresh), então este conjunto zera sozinho. Evita chave duplicada no LazyColumn quando a
    // ITAD repete um jogo na virada de página.
    private val seenIds: MutableSet<String> = ConcurrentHashMap.newKeySet()

    private var prefsLoaded = false
    private var cachedKeyshopEnabled = true
    private var cachedIgnoredIds: Set<String> = emptySet()
    private var cachedGgDealsKey: String? = null

    private suspend fun ensurePrefsLoaded() {
        if (prefsLoaded) return
        cachedKeyshopEnabled = runCatching { userPreferencesDataStore?.getKeyshopEnabled()?.first() }.getOrNull() ?: true
        cachedIgnoredIds = runCatching { userPreferencesDataStore?.getIgnoredKeyshopGameIds()?.first() }.getOrNull() ?: emptySet()
        cachedGgDealsKey = runCatching { apiKeyDataStore?.getGgDealsKey()?.first() }.getOrNull()
        prefsLoaded = true
    }

    override fun getRefreshKey(state: PagingState<Int, Deal>): Int? = state.anchorPosition?.let { anchor ->
        val pagina = state.closestPageToPosition(anchor)
        val atual =
            pagina?.prevKey?.let { decodePage(it) + 1 }
                ?: pagina?.nextKey?.let { (decodePage(it) - 1).coerceAtLeast(0) }
        atual?.let { encodeKey(it, 0) }
    }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Deal> {
        val key = params.key ?: 0
        val page = decodePage(key)
        val emptyCount = decodeEmptyCount(key)
        val popularOffset = page * POPULAR_BATCH
        return try {
            ensurePrefsLoaded()
            val popular =
                itadApiService.getMostPopular(
                    offset = popularOffset,
                    limit = POPULAR_BATCH,
                )

            if (popular.isEmpty()) {
                return LoadResult.Page(data = emptyList(), prevKey = null, nextKey = null)
            }

            val rankMap = popular.associate { it.id to it.position }
            val titleMap = popular.associate { it.id to it.title }
            val ids = popular.map { it.id }

            // Fetch prices in chunks to avoid 400 errors from too many IDs
            val pricesWithDeals =
                ids.chunked(PRICES_CHUNK).flatMap { chunk ->
                    itadApiService.getPrices(
                        deals = true,
                        vouchers = true,
                        country = filter.country,
                        ids = chunk,
                    )
                }

            val maxPrice = filter.maxPrice
            val minPrice = filter.minPrice
            val keyshopOnly = filter.storeIds.singleOrNull() == "keyshop"
            val nonKeyshopStoreIds = filter.storeIds.filter { it != "keyshop" }

            val keyshopAllowedByFilter = filter.storeIds.isEmpty() || "keyshop" in filter.storeIds

            val deals =
                pricesWithDeals
                    .filter { it.deals.isNotEmpty() }
                    .mapNotNull { priceDto ->
                        val bestDeal =
                            priceDto.deals
                                .filter { d ->
                                    isShopAllowed(
                                        shopName = d.shop.name,
                                        drmName = d.drm.joinToString(", ") { it.name },
                                        disabledStores = filter.disabledStores,
                                    )
                                }.minByOrNull { it.price.amount }
                                ?: return@mapNotNull null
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
                            isAllTimeLow = bestDeal.flag == "H",
                            isFree = bestDeal.price.amount == 0.0,
                            isHotDeal = bestDeal.flag == "N",
                            lastChange = parseIsoInstantMillis(bestDeal.timestamp),
                            currency = bestDeal.price.currency,
                            rank = rankMap[priceDto.id] ?: Int.MAX_VALUE,
                            voucher = bestDeal.voucher?.takeIf { it.isNotBlank() },
                        )
                    }.filter { deal ->
                        val meetsDiscount = deal.savings >= filter.minDiscount
                        val meetsMaxPrice = maxPrice == null || deal.salePrice <= maxPrice
                        val meetsMinPrice = minPrice == null || deal.salePrice >= minPrice
                        // "keyshop" não é um storeId do ITAD — quando for o único filtro, deixa tudo passar
                        // para depois filtrar pelos deals que tiverem preço keyshop
                        val meetsStore =
                            filter.storeIds.isEmpty() ||
                                keyshopOnly ||
                                deal.storeId in nonKeyshopStoreIds
                        meetsDiscount && meetsMaxPrice && meetsMinPrice && meetsStore
                    }.sortedBy { it.rank }

            // Enrich with covers: batch DB query first, then limited API calls
            val cachedCovers = mutableMapOf<String, String>()
            runCatching { gameDao.getByIds(deals.map { it.id }) }
                .getOrElse { emptyList() }
                .forEach { entity -> entity.coverUrl?.takeIf { it.isNotBlank() }?.let { cachedCovers[entity.id] = it } }
            val toFetch = deals.filter { it.id !in cachedCovers }.take(MAX_COVER_ENRICHMENTS)
            if (toFetch.isNotEmpty()) {
                coroutineScope {
                    toFetch
                        .map { deal ->
                            async {
                                try {
                                    val info = itadApiService.getGameInfo(deal.id)
                                    val coverUrl =
                                        info.assets?.banner600
                                            ?: info.assets?.banner400
                                            ?: info.assets?.banner300
                                            ?: info.assets?.banner145
                                            ?: info.assets?.boxart
                                            ?: info.appid?.let {
                                                "https://cdn.akamai.steamstatic.com/steam/apps/$it/header.jpg"
                                            }
                                    if (coverUrl != null) {
                                        cachedCovers[deal.id] = coverUrl
                                        gameDao.upsert(
                                            GameEntity(
                                                id = deal.id,
                                                title = deal.title,
                                                coverUrl = coverUrl,
                                                steamAppId = info.appid,
                                                cachedAt = 0L,
                                            ),
                                        )
                                    } else {
                                        val appId = info.appid
                                        if (appId != null) runCatching { gameDao.updateSteamAppIdIfMissing(deal.id, appId) }
                                    }
                                } catch (_: Exception) {
                                    // skip
                                }
                            }
                        }.awaitAll()
                }
            }
            val withCovers =
                deals.map { deal ->
                    val cover = cachedCovers[deal.id]
                    if (cover != null) deal.copy(coverUrl = cover) else deal
                }
            var enriched = enrichWithVoucherAtl(enrichWithKeyshop(withCovers, substituteStore = keyshopAllowedByFilter))
            if (keyshopOnly) enriched = enriched.filter { it.storeName == "Keyshop" }

            val novos = enriched.filter { seenIds.add(it.id) }
            val newEmptyCount = if (novos.isEmpty()) emptyCount + 1 else 0

            val acabou = popular.size < POPULAR_BATCH || newEmptyCount >= MAX_EMPTY_BATCHES

            LoadResult.Page(
                data = novos,
                prevKey = if (page == 0) null else encodeKey(page - 1, 0),
                nextKey = if (acabou) null else encodeKey(page + 1, newEmptyCount),
            )
        } catch (e: Exception) {
            Timber.e(e, "PopularDealsPagingSource error at page=$page")
            LoadResult.Error(e)
        }
    }

    private suspend fun enrichWithKeyshop(
        deals: List<Deal>,
        substituteStore: Boolean = true,
    ): List<Deal> {
        if (!cachedKeyshopEnabled) return deals

        val ggService = ggDealsApiService ?: return deals
        val key = cachedGgDealsKey
        if (key.isNullOrBlank()) return deals

        val ignoredIds = cachedIgnoredIds

        // Batch Room query instead of N sequential getById calls
        val nonIgnoredDealIds = deals.filter { it.id !in ignoredIds }.map { it.id }
        val cachedGames = if (nonIgnoredDealIds.isEmpty()) {
            emptyMap()
        } else {
            runCatching { gameDao.getByIds(nonIgnoredDealIds).associateBy { it.id } }.getOrElse { emptyMap() }
        }

        val steamAppIdToDealId = mutableMapOf<Int, String>()
        val missingFromRoom = mutableListOf<String>()
        for (deal in deals) {
            if (deal.id in ignoredIds) continue
            val steamAppId = cachedGames[deal.id]?.steamAppId
            if (steamAppId != null) {
                steamAppIdToDealId[steamAppId] = deal.id
            } else {
                missingFromRoom.add(deal.id)
            }
        }

        // Parallel steamAppId fetches for games not cached in Room (cap at 10)
        if (missingFromRoom.isNotEmpty()) {
            val fetched = coroutineScope {
                missingFromRoom
                    .take(10)
                    .map { dealId ->
                        async {
                            val appId = runCatching { itadApiService.getGameInfo(dealId).appid }.getOrNull()
                            if (appId != null) {
                                runCatching { gameDao.updateSteamAppIdIfMissing(dealId, appId) }
                                appId to dealId
                            } else {
                                null
                            }
                        }
                    }.awaitAll()
                    .filterNotNull()
            }
            fetched.forEach { (appId, dealId) -> steamAppIdToDealId[appId] = dealId }
        }

        if (steamAppIdToDealId.isEmpty()) return deals

        val keyshopData =
            runCatching {
                ggService.getPricesBySteamAppId(ids = steamAppIdToDealId.keys.joinToString(","), region = "br").data
            }.getOrElse { return deals }

        return deals.map { deal ->
            if (deal.id in ignoredIds) return@map deal
            val steamAppId =
                steamAppIdToDealId.entries.firstOrNull { it.value == deal.id }?.key
                    ?: cachedGames[deal.id]?.steamAppId
                    ?: return@map deal
            // A GG.deals responde em USD quando não há mercado keyshop no Brasil, mesmo com region=br.
            // Comparar esse valor com o preço em reais troca a loja oficial por um "Keyshop" falso.
            val keyshopPrice =
                keyshopData[steamAppId.toString()]
                    ?.prices
                    ?.takeIf { it.currency.isInCurrency(deal.currency) }
                    ?.currentKeyshops
                    ?.toDoubleOrNull()
                    ?: return@map deal
            if (keyshopPrice < deal.salePrice && substituteStore) {
                val newSavings =
                    if (deal.normalPrice > 0) {
                        discountPercent(keyshopPrice, deal.normalPrice)
                    } else {
                        deal.savings
                    }
                deal.copy(salePrice = keyshopPrice, storeName = "Keyshop", savings = newSavings, isAllTimeLow = false, isHotDeal = false)
            } else {
                deal
            }
        }
    }

    private suspend fun enrichWithVoucherAtl(deals: List<Deal>): List<Deal> {
        if (deals.isEmpty()) return deals
        val ids = deals.map { it.gameId }.distinct()
        val historyLows =
            try {
                ids
                    .chunked(50)
                    .flatMap { chunk ->
                        itadApiService.getHistoryLow(ids = chunk)
                    }.associate { it.id to it.low }
            } catch (_: Exception) {
                return deals
            }
        return deals.map { deal ->
            val low = historyLows[deal.gameId] ?: return@map deal
            // Só compara aritmética se ambos os preços estão na mesma moeda — evita marcar
            // tags HOT/ATL falsas quando a ITAD retorna deal em USD/EUR (ex: Humble sem
            // cobertura BRL para alguns jogos) sendo comparado com historylow em BRL.
            if (!low.price.currency.isInCurrency(deal.currency)) return@map deal
            val lowPrice = low.price.amount
            if (deal.salePrice <= lowPrice && !deal.isAllTimeLow && !deal.isHotDeal) {
                if (deal.salePrice < lowPrice) {
                    deal.copy(isHotDeal = true)
                } else {
                    deal.copy(isAllTimeLow = true)
                }
            } else {
                deal
            }
        }
    }
}
