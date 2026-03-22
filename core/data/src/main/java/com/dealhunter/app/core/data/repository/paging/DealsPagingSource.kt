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

    override fun getRefreshKey(state: PagingState<Int, Deal>): Int? =
        state.anchorPosition?.let { anchor ->
            state.closestPageToPosition(anchor)?.prevKey?.plus(pageSize)
                ?: state.closestPageToPosition(anchor)?.nextKey?.minus(pageSize)
        }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Deal> {
        val offset = params.key ?: 0
        return try {
            // For LOWEST_PRICE filter, force sort by price ascending
            val effectiveSort = when (filter.flagFilter) {
                DealFlagFilter.LOWEST_PRICE -> "price"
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
            val deals = with(ItadMapper) {
                response.list
                    .filter { deal ->
                        val meetsDiscount = deal.deal.cut >= filter.minDiscount
                        val meetsMaxPrice = maxPrice == null || deal.deal.price.amount <= maxPrice
                        val meetsMinPrice = minPrice == null || deal.deal.price.amount >= minPrice
                        val meetsFlag = when (filter.flagFilter) {
                            DealFlagFilter.NONE -> true
                            DealFlagFilter.ALL_TIME_LOW -> deal.deal.flag == "L"
                            DealFlagFilter.NEW_HISTORICAL_LOW -> deal.deal.flag == "H" || deal.deal.flag == "L"
                            DealFlagFilter.LOWEST_PRICE -> true // handled by sort
                        }
                        meetsDiscount && meetsMaxPrice && meetsMinPrice && meetsFlag
                    }
                    .map { it.toDomain() }
            }

            LoadResult.Page(
                data = deals,
                prevKey = if (offset == 0) null else maxOf(0, offset - params.loadSize),
                nextKey = if (!response.hasMore || deals.isEmpty()) null else offset + params.loadSize,
            )
        } catch (e: Exception) {
            Timber.e(e, "DealsPagingSource error at offset=$offset")
            LoadResult.Error(e)
        }
    }
}
