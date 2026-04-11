package com.dealhunter.app.core.data.repository.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.dealhunter.app.core.domain.model.Deal
import com.dealhunter.app.core.domain.repository.DealFlagFilter
import com.dealhunter.app.core.domain.repository.DealsFilter
import com.dealhunter.app.core.network.mapper.ItadMapper
import com.dealhunter.app.core.network.service.ItadApiService
import timber.log.Timber

class DealsPagingSource(
    private val itadApiService: ItadApiService,
    private val filter: DealsFilter,
    private val pageSize: Int = 20,
) : PagingSource<Int, Deal>() {

    companion object {
        // Number of consecutive empty-after-filtering pages before stopping
        private const val MAX_EMPTY_PAGES = 3
        // Encoded in key: offset | (emptyCount << 20)
        private fun encodeKey(offset: Int, emptyCount: Int) = offset or (emptyCount shl 20)
        private fun decodeOffset(key: Int) = key and 0xFFFFF
        private fun decodeEmptyCount(key: Int) = (key ushr 20) and 0xF
    }

    override fun getRefreshKey(state: PagingState<Int, Deal>): Int? =
        state.anchorPosition?.let { anchor ->
            state.closestPageToPosition(anchor)?.prevKey?.let { encodeKey(decodeOffset(it) + pageSize, 0) }
                ?: state.closestPageToPosition(anchor)?.nextKey?.let { encodeKey(maxOf(0, decodeOffset(it) - pageSize), 0) }
        }

    private suspend fun enrichWithVoucherAtl(deals: List<Deal>): List<Deal> {
        if (deals.isEmpty()) return deals
        val ids = deals.map { it.gameId }.distinct()
        val historyLows = try {
            ids.chunked(50).flatMap { chunk ->
                itadApiService.getHistoryLow(ids = chunk)
            }.associate { it.id to it.low }
        } catch (_: Exception) {
            return deals
        }
        return deals.map { deal ->
            val low = historyLows[deal.gameId] ?: return@map deal
            val lowPrice = low.price.amount
            if (deal.salePrice <= lowPrice && !deal.isAllTimeLow && !deal.isHotDeal) {
                if (deal.salePrice < lowPrice) deal.copy(isHotDeal = true)
                else deal.copy(isAllTimeLow = true)
            } else deal
        }
    }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Deal> {
        val key = params.key ?: 0
        val offset = decodeOffset(key)
        val emptyCount = decodeEmptyCount(key)
        return try {
            val effectiveSort = when (filter.flagFilter) {
                DealFlagFilter.LOWEST_STORE_PRICE -> "price"
                else -> filter.sortBy
            }

            val response = itadApiService.getDeals(
                offset = offset,
                limit = params.loadSize,
                sort = effectiveSort,
                shops = filter.storeIds.joinToString(",").takeIf { it.isNotBlank() },
                country = filter.country,
            )

            val maxPrice = filter.maxPrice
            val minPrice = filter.minPrice
            var deals = with(ItadMapper) {
                response.list
                    .filter { deal ->
                        val meetsDiscount = deal.deal.cut >= filter.minDiscount
                        val meetsMaxPrice = maxPrice == null || deal.deal.price.amount <= maxPrice
                        val meetsMinPrice = minPrice == null || deal.deal.price.amount >= minPrice
                        val meetsFlag = when (filter.flagFilter) {
                            DealFlagFilter.NONE -> true
                            // H = Historical low (menor preço histórico)
                            DealFlagFilter.HISTORICAL_LOW -> deal.deal.flag == "H"
                            // N = New historical low (novo menor preço histórico)
                            DealFlagFilter.NEW_HISTORICAL_LOW -> deal.deal.flag == "N"
                            // S = Lowest store price
                            DealFlagFilter.LOWEST_STORE_PRICE -> deal.deal.flag == "S"
                        }
                        val isNotEpic = !deal.deal.shop.name.contains("Epic", ignoreCase = true)
                        val isSteamDrm = deal.deal.drm.isEmpty() || deal.deal.drm.any { it.name.contains("Steam", ignoreCase = true) }
                        meetsDiscount && meetsMaxPrice && meetsMinPrice && meetsFlag && isNotEpic && isSteamDrm
                    }
                    .map { it.toDomain() }
            }

            // Enriquecer com ATL via voucher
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
