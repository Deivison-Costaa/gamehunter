package com.dealhunter.app.core.data.repository.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.dealhunter.app.core.data.database.dao.GameDao
import com.dealhunter.app.core.data.database.entity.GameEntity
import com.dealhunter.app.core.domain.model.Deal
import com.dealhunter.app.core.domain.repository.DealsFilter
import com.dealhunter.app.core.network.service.ItadApiService
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import timber.log.Timber

/**
 * PagingSource that uses ITAD's most-popular endpoint cross-referenced
 * with active deals to show truly popular games on sale.
 */
class PopularDealsPagingSource(
    private val itadApiService: ItadApiService,
    private val filter: DealsFilter,
    private val gameDao: GameDao,
    private val pageSize: Int = 20,
) : PagingSource<Int, Deal>() {

    companion object {
        private const val POPULAR_BATCH = 50
        private const val PRICES_CHUNK = 50
        private const val MAX_COVER_ENRICHMENTS = 5
    }

    override fun getRefreshKey(state: PagingState<Int, Deal>): Int? =
        state.anchorPosition?.let { anchor ->
            state.closestPageToPosition(anchor)?.prevKey?.plus(1)
                ?: state.closestPageToPosition(anchor)?.nextKey?.minus(1)
        }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Deal> {
        val page = params.key ?: 0
        val popularOffset = page * POPULAR_BATCH
        return try {
            val popular = itadApiService.getMostPopular(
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
            val pricesWithDeals = ids.chunked(PRICES_CHUNK).flatMap { chunk ->
                itadApiService.getPrices(
                    deals = true,
                    vouchers = true,
                    country = filter.country,
                    ids = chunk,
                )
            }

            val maxPrice = filter.maxPrice
            val minPrice = filter.minPrice

            val deals = pricesWithDeals
                .filter { it.deals.isNotEmpty() }
                .mapNotNull { priceDto ->
                    val bestDeal = priceDto.deals
                        .filter { d ->
                            !d.shop.name.contains("Epic", ignoreCase = true) &&
                                (d.drm.isEmpty() || d.drm.any { it.name.contains("Steam", ignoreCase = true) })
                        }
                        .minByOrNull { it.price.amount }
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
                        lastChange = parseTimestamp(bestDeal.timestamp),
                        currency = bestDeal.price.currency,
                        rank = rankMap[priceDto.id] ?: Int.MAX_VALUE,
                        voucher = bestDeal.voucher?.takeIf { it.isNotBlank() },
                    )
                }
                .filter { deal ->
                    val meetsDiscount = deal.savings >= filter.minDiscount
                    val meetsMaxPrice = maxPrice == null || deal.salePrice <= maxPrice
                    val meetsMinPrice = minPrice == null || deal.salePrice >= minPrice
                    val meetsStore = filter.storeIds.isEmpty() || deal.storeId in filter.storeIds
                    meetsDiscount && meetsMaxPrice && meetsMinPrice && meetsStore
                }
                .sortedBy { it.rank }

            // Enrich with covers: DB cache first, then limited API calls
            val cachedCovers = mutableMapOf<String, String>()
            for (deal in deals) {
                val cached = gameDao.getById(deal.id)
                if (!cached?.coverUrl.isNullOrBlank()) {
                    cachedCovers[deal.id] = cached!!.coverUrl!!
                }
            }
            val toFetch = deals.filter { it.id !in cachedCovers }.take(MAX_COVER_ENRICHMENTS)
            if (toFetch.isNotEmpty()) {
                coroutineScope {
                    toFetch.map { deal ->
                        async {
                            try {
                                val info = itadApiService.getGameInfo(deal.id)
                                val coverUrl = info.assets?.banner600
                                    ?: info.assets?.banner400
                                    ?: info.assets?.banner300
                                    ?: info.assets?.banner145
                                    ?: info.assets?.boxart
                                    ?: info.appid?.let {
                                        "https://cdn.akamai.steamstatic.com/steam/apps/$it/header.jpg"
                                    }
                                if (coverUrl != null) {
                                    cachedCovers[deal.id] = coverUrl
                                    gameDao.upsert(GameEntity(id = deal.id, title = deal.title, coverUrl = coverUrl, cachedAt = System.currentTimeMillis()))
                                }
                            } catch (_: Exception) { /* skip */ }
                        }
                    }.awaitAll()
                }
            }
            val withCovers = deals.map { deal ->
                val cover = cachedCovers[deal.id]
                if (cover != null) deal.copy(coverUrl = cover) else deal
            }
            val enriched = enrichWithVoucherAtl(withCovers)

            LoadResult.Page(
                data = enriched,
                prevKey = if (page == 0) null else page - 1,
                nextKey = if (popular.size < POPULAR_BATCH || enriched.isEmpty()) null else page + 1,
            )
        } catch (e: Exception) {
            Timber.e(e, "PopularDealsPagingSource error at page=$page")
            LoadResult.Error(e)
        }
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

    private fun parseTimestamp(timestamp: String?): Long {
        if (timestamp == null) return 0L
        return try {
            java.time.Instant.parse(timestamp).toEpochMilli()
        } catch (_: Exception) {
            0L
        }
    }
}
