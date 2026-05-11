package com.dealhunter.app.core.data.repository.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.dealhunter.app.core.data.database.dao.GameDao
import com.dealhunter.app.core.data.datastore.ApiKeyDataStore
import com.dealhunter.app.core.data.datastore.UserPreferencesDataStore
import com.dealhunter.app.core.data.util.isShopAllowed
import com.dealhunter.app.core.domain.model.Deal
import com.dealhunter.app.core.domain.repository.DealFlagFilter
import com.dealhunter.app.core.domain.repository.DealsFilter
import com.dealhunter.app.core.network.mapper.ItadMapper
import com.dealhunter.app.core.network.service.GgDealsApiService
import com.dealhunter.app.core.network.service.ItadApiService
import kotlinx.coroutines.flow.first
import timber.log.Timber

class DealsPagingSource(
    private val itadApiService: ItadApiService,
    private val filter: DealsFilter,
    private val pageSize: Int = 20,
    private val ggDealsApiService: GgDealsApiService? = null,
    private val gameDao: GameDao? = null,
    private val apiKeyDataStore: ApiKeyDataStore? = null,
    private val userPreferencesDataStore: UserPreferencesDataStore? = null,
) : PagingSource<Int, Deal>() {
    companion object {
        // Number of consecutive empty-after-filtering pages before stopping.
        // 8 em vez de 3 — com filtros restritivos (Steam + Hot deals), o servidor pode
        // retornar várias páginas seguidas de deals Epic/non-Steam antes dos válidos.
        private const val MAX_EMPTY_PAGES = 8

        // Encoded in key: offset | (emptyCount << 20)
        private fun encodeKey(
            offset: Int,
            emptyCount: Int,
        ) = offset or (emptyCount shl 20)

        private fun decodeOffset(key: Int) = key and 0xFFFFF

        private fun decodeEmptyCount(key: Int) = (key ushr 20) and 0xF
    }

    override fun getRefreshKey(state: PagingState<Int, Deal>): Int? = state.anchorPosition?.let { anchor ->
        state.closestPageToPosition(anchor)?.prevKey?.let { encodeKey(decodeOffset(it) + pageSize, 0) }
            ?: state.closestPageToPosition(anchor)?.nextKey?.let { encodeKey(maxOf(0, decodeOffset(it) - pageSize), 0) }
    }

    /**
     * Filtra [deals] mantendo apenas os jogos onde uma das [selectedStoreIds] tem o menor preço
     * entre todas as lojas habilitadas. Busca todos os preços via ITAD para comparação.
     * Se a chamada falhar, retorna a lista original sem filtrar (fallback conservador).
     */
    private suspend fun filterToStoreLeader(
        deals: List<Deal>,
        selectedStoreIds: Set<String>,
        filter: DealsFilter,
    ): List<Deal> {
        val gameIds = deals.map { it.id }
        val allPrices = runCatching {
            itadApiService.getPrices(ids = gameIds, country = filter.country)
        }.getOrNull() ?: return deals

        return deals.filter { deal ->
            // Se enrichWithKeyshop já substituiu por "Keyshop", o keyshop ganhou a loja selecionada
            // → excluir. Não precisamos de comparação extra de preço.
            if (deal.storeName == "Keyshop") return@filter false

            val gamePrices = allPrices.find { it.id == deal.id }?.deals ?: return@filter true

            // Menor preço entre TODAS as lojas ITAD habilitadas (comparação global sem keyshop,
            // pois o keyshop já foi tratado acima via deal.storeName)
            val cheapestOverall = gamePrices
                .filter { item ->
                    isShopAllowed(
                        shopName = item.shop.name,
                        drmName = item.drm.firstOrNull()?.name ?: "",
                        disabledStores = filter.disabledStores,
                    )
                }
                .minByOrNull { it.price.amount }
                ?.price?.amount ?: return@filter true

            // Menor preço da(s) loja(s) selecionada(s)
            val selectedStorePrice = gamePrices
                .filter { item -> item.shop.id.toString() in selectedStoreIds }
                .minByOrNull { it.price.amount }
                ?.price?.amount ?: return@filter false

            // Mantém se a loja selecionada empatar ou vencer o preço ITAD global
            selectedStorePrice <= cheapestOverall * 1.01
        }
    }

    private suspend fun enrichWithKeyshop(
        deals: List<Deal>,
        substituteStore: Boolean = true,
    ): List<Deal> {
        val keyshopEnabled = runCatching { userPreferencesDataStore?.getKeyshopEnabled()?.first() }.getOrNull() ?: true
        if (!keyshopEnabled) return deals

        val dao = gameDao ?: return deals
        val ggService = ggDealsApiService ?: return deals
        val key = apiKeyDataStore?.getGgDealsKey()?.first()
        if (key.isNullOrBlank()) return deals

        val ignoredIds = runCatching { userPreferencesDataStore?.getIgnoredKeyshopGameIds()?.first() }.getOrNull() ?: emptySet()

        // Map steamAppId -> dealId, collecting which deals are missing steamAppId in Room
        val steamAppIdToDealId = mutableMapOf<Int, String>()
        val missingFromRoom = mutableListOf<String>()
        for (deal in deals) {
            if (deal.id in ignoredIds) continue
            val steamAppId = runCatching { dao.getById(deal.id) }.getOrNull()?.steamAppId
            if (steamAppId != null) {
                steamAppIdToDealId[steamAppId] = deal.id
            } else {
                missingFromRoom.add(deal.id)
            }
        }

        // Fallback: fetch steamAppId from ITAD for games not yet cached (cap at 10 to respect rate limits)
        for (dealId in missingFromRoom.take(10)) {
            val appId = runCatching { itadApiService.getGameInfo(dealId).appid }.getOrNull() ?: continue
            steamAppIdToDealId[appId] = dealId
            // Cache for future pages
            runCatching { dao.updateSteamAppIdIfMissing(dealId, appId) }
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
                    ?: runCatching { dao.getById(deal.id) }.getOrNull()?.steamAppId
                    ?: return@map deal
            val keyshopPrice =
                keyshopData[steamAppId.toString()]?.prices?.currentKeyshops?.toDoubleOrNull()
                    ?: return@map deal
            if (keyshopPrice < deal.salePrice && substituteStore) {
                val newSavings =
                    if (deal.normalPrice > 0) {
                        ((1.0 - keyshopPrice / deal.normalPrice) * 100).toInt().coerceIn(0, 100)
                    } else {
                        deal.savings
                    }
                // Reset ATL/HOT flags — enrichWithVoucherAtl re-avaliará com o preço keyshop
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

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Deal> {
        val key = params.key ?: 0
        val offset = decodeOffset(key)
        val emptyCount = decodeEmptyCount(key)
        return try {
            val effectiveSort =
                when (filter.flagFilter) {
                    DealFlagFilter.LOWEST_STORE_PRICE -> "price"
                    else -> filter.sortBy
                }

            val keyshopOnly = filter.storeIds.singleOrNull() == "keyshop"
            val nonKeyshopStoreIds = filter.storeIds.filter { it != "keyshop" }.toSet()
            val itadShops = nonKeyshopStoreIds
                .joinToString(",")
                .takeIf { it.isNotBlank() }

            val response =
                itadApiService.getDeals(
                    offset = offset,
                    limit = params.loadSize,
                    sort = effectiveSort,
                    shops = itadShops,
                    country = filter.country,
                )

            val maxPrice = filter.maxPrice
            val minPrice = filter.minPrice
            var deals =
                with(ItadMapper) {
                    response.list
                        .filter { deal ->
                            val meetsDiscount = deal.deal.cut >= filter.minDiscount
                            val meetsMaxPrice = maxPrice == null || deal.deal.price.amount <= maxPrice
                            val meetsMinPrice = minPrice == null || deal.deal.price.amount >= minPrice
                            val meetsFlag =
                                when (filter.flagFilter) {
                                    DealFlagFilter.NONE -> true
                                    // H = Historical low (menor preço histórico)
                                    DealFlagFilter.HISTORICAL_LOW -> deal.deal.flag == "H"
                                    // N = New historical low (novo menor preço histórico)
                                    DealFlagFilter.NEW_HISTORICAL_LOW -> deal.deal.flag == "N"
                                    // S = Lowest store price
                                    DealFlagFilter.LOWEST_STORE_PRICE -> deal.deal.flag == "S"
                                }
                            val shopAllowed = isShopAllowed(
                                shopName = deal.deal.shop.name,
                                drmName = deal.deal.drm.firstOrNull()?.name ?: "",
                                disabledStores = filter.disabledStores,
                            )
                            meetsDiscount && meetsMaxPrice && meetsMinPrice && meetsFlag && shopAllowed
                        }.map { it.toDomain() }
                }

            // Enriquece com keyshop sempre com substituição total — assim, se o keyshop ganhou,
            // deal.storeName = "Keyshop". filterToStoreLeader usa isso para saber se o keyshop
            // bateu a loja selecionada, excluindo corretamente o deal do resultado.
            deals = enrichWithKeyshop(deals, substituteStore = true)
            if (keyshopOnly) deals = deals.filter { it.storeName == "Keyshop" }

            // Opção 1: quando há filtro de loja específica, mantém apenas jogos onde
            // a loja selecionada tem o menor preço (incluindo comparação com keyshop).
            if (nonKeyshopStoreIds.isNotEmpty() && deals.isNotEmpty()) {
                deals = filterToStoreLeader(deals, nonKeyshopStoreIds, filter)
            }

            deals = enrichWithVoucherAtl(deals)

            val nextOffset = offset + params.loadSize
            val newEmptyCount = if (deals.isEmpty()) emptyCount + 1 else 0
            val hasNextPage = response.hasMore && newEmptyCount < MAX_EMPTY_PAGES

            LoadResult.Page(
                data = deals,
                prevKey = if (offset == 0) null else encodeKey(maxOf(0, offset - params.loadSize), 0),
                nextKey = if (hasNextPage) encodeKey(nextOffset, newEmptyCount) else null,
            )
        } catch (e: Exception) {
            Timber.e(e, "DealsPagingSource error at offset=$offset")
            LoadResult.Error(e)
        }
    }
}
