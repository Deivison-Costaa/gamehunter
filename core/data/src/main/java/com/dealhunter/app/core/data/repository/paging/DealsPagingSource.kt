package com.dealhunter.app.core.data.repository.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.dealhunter.app.core.data.database.dao.GameDao
import com.dealhunter.app.core.data.datastore.ApiKeyDataStore
import com.dealhunter.app.core.data.datastore.UserPreferencesDataStore
import com.dealhunter.app.core.data.util.isInCurrency
import com.dealhunter.app.core.data.util.isShopAllowed
import com.dealhunter.app.core.domain.model.Deal
import com.dealhunter.app.core.domain.pricing.ItadFlag
import com.dealhunter.app.core.domain.pricing.KeyshopStore
import com.dealhunter.app.core.domain.pricing.withHistoryLow
import com.dealhunter.app.core.domain.pricing.withKeyshopOffer
import com.dealhunter.app.core.domain.repository.DealFlagFilter
import com.dealhunter.app.core.domain.repository.DealsFilter
import com.dealhunter.app.core.domain.util.suspendRunCatching
import com.dealhunter.app.core.network.dto.itad.ItadHistoryLowItemDto
import com.dealhunter.app.core.network.dto.itad.ItadPriceDto
import com.dealhunter.app.core.network.mapper.ItadMapper
import com.dealhunter.app.core.network.service.GgDealsApiService
import com.dealhunter.app.core.network.service.ItadApiService
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import timber.log.Timber
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.cancellation.CancellationException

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

    // Uma instância de PagingSource vale por uma geração da lista (o Pager cria outra a cada
    // refresh), então este conjunto zera sozinho. Evita chave duplicada no LazyColumn quando a
    // ITAD repete um jogo na virada de página.
    private val seenIds: MutableSet<String> = ConcurrentHashMap.newKeySet()

    // Cached per-instance to avoid repeated DataStore reads on every page load.
    private var prefsLoaded = false
    private var cachedKeyshopEnabled = true
    private var cachedIgnoredIds: Set<String> = emptySet()
    private var cachedGgDealsKey: String? = null

    private suspend fun ensurePrefsLoaded() {
        if (prefsLoaded) return
        cachedKeyshopEnabled = suspendRunCatching { userPreferencesDataStore?.getKeyshopEnabled()?.first() }.getOrNull() ?: true
        cachedIgnoredIds = suspendRunCatching { userPreferencesDataStore?.getIgnoredKeyshopGameIds()?.first() }.getOrNull() ?: emptySet()
        cachedGgDealsKey = suspendRunCatching { apiKeyDataStore?.getGgDealsKey()?.first() }.getOrNull()
        prefsLoaded = true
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
        allPrices: List<ItadPriceDto>?,
    ): List<Deal> {
        // Sem os preços de todas as lojas não dá para saber quem lidera: mantém a página como veio.
        if (allPrices == null) return deals

        return deals.filter { deal ->
            // Se enrichWithKeyshop já substituiu por "Keyshop", o keyshop ganhou a loja selecionada
            // → excluir. Não precisamos de comparação extra de preço.
            if (deal.storeName == KeyshopStore.LABEL) return@filter false

            // Só compara preços na mesma moeda da oferta: um valor em USD (loja sem cobertura BRL)
            // parece "mais barato" que o equivalente em reais e excluiria jogos indevidamente.
            val gamePrices = allPrices
                .find { it.id == deal.id }
                ?.deals
                ?.filter { it.price.currency.isInCurrency(deal.currency) }
                ?: return@filter true

            // Menor preço entre TODAS as lojas ITAD habilitadas (comparação global sem keyshop,
            // pois o keyshop já foi tratado acima via deal.storeName)
            val cheapestOverall = gamePrices
                .filter { item ->
                    isShopAllowed(
                        shopName = item.shop.name,
                        drmName = item.drm.joinToString(", ") { it.name },
                        disabledStores = filter.disabledStores,
                    )
                }.minByOrNull { it.price.amount }
                ?.price
                ?.amount ?: return@filter true

            // Menor preço da(s) loja(s) selecionada(s)
            val selectedStorePrice = gamePrices
                .filter { item -> item.shop.id.toString() in selectedStoreIds }
                .minByOrNull { it.price.amount }
                ?.price
                ?.amount ?: return@filter false

            // Mantém se a loja selecionada empatar ou vencer o preço ITAD global
            selectedStorePrice <= cheapestOverall * STORE_LEADER_TOLERANCE
        }
    }

    private suspend fun enrichWithKeyshop(
        deals: List<Deal>,
        substituteStore: Boolean = true,
    ): List<Deal> {
        if (!cachedKeyshopEnabled) return deals

        val dao = gameDao ?: return deals
        val ggService = ggDealsApiService ?: return deals
        val key = cachedGgDealsKey
        if (key.isNullOrBlank()) return deals

        val ignoredIds = cachedIgnoredIds

        // Batch Room query instead of N sequential getById calls
        val nonIgnoredDealIds = deals.filter { it.id !in ignoredIds }.map { it.id }
        val cachedGames = if (nonIgnoredDealIds.isEmpty()) {
            emptyMap()
        } else {
            suspendRunCatching { dao.getByIds(nonIgnoredDealIds).associateBy { it.id } }.getOrElse { emptyMap() }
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
                            val appId = suspendRunCatching { itadApiService.getGameInfo(dealId).appid }.getOrNull()
                            if (appId != null) {
                                suspendRunCatching { dao.updateSteamAppIdIfMissing(dealId, appId) }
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
            suspendRunCatching {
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
            if (substituteStore) deal.withKeyshopOffer(keyshopPrice) else deal
        }
    }

    private suspend fun fetchAtlData(gameIds: List<String>): Map<String, ItadHistoryLowItemDto?> = suspendRunCatching {
        gameIds
            .distinct()
            .chunked(50)
            .flatMap { itadApiService.getHistoryLow(ids = it) }
            .associate { it.id to it.low }
    }.getOrElse { emptyMap() }

    private fun applyAtl(
        deals: List<Deal>,
        historyLows: Map<String, ItadHistoryLowItemDto?>,
    ): List<Deal> {
        if (historyLows.isEmpty()) return deals
        return deals.map { deal ->
            val low = historyLows[deal.gameId] ?: return@map deal
            // Só compara aritmética se ambos os preços estão na mesma moeda — evita marcar
            // tags HOT/ATL falsas quando a ITAD retorna deal em USD/EUR (ex: Humble sem
            // cobertura BRL para alguns jogos) sendo comparado com historylow em BRL.
            if (!low.price.currency.isInCurrency(deal.currency)) return@map deal
            deal.withHistoryLow(low.price.amount)
        }
    }

    /**
     * Enriquecimento da página: keyshop, filtro "loja líder" e selos HOT/ATL. As chamadas de rede
     * independentes (minimo histórico e preços de todas as lojas) saem em paralelo com o keyshop;
     * `applyAtl` precisa do preço final (pós-keyshop), então roda por último.
     */
    private suspend fun enrichPage(
        pageDeals: List<Deal>,
        keyshopOnly: Boolean,
        nonKeyshopStoreIds: Set<String>,
    ): List<Deal> = coroutineScope {
        var deals = pageDeals
        val gameIds = deals.map { it.gameId }
        val atlDeferred = async { fetchAtlData(gameIds) }
        // O filtro "loja líder" precisa dos preços de todas as lojas; essa chamada não depende
        // do keyshop nem do ATL, então roda junto com eles em vez de depois (menos 1 round-trip).
        val pricesDeferred =
            if (nonKeyshopStoreIds.isNotEmpty() && deals.isNotEmpty()) {
                async {
                    suspendRunCatching {
                        itadApiService.getPrices(ids = gameIds, country = filter.country, vouchers = true)
                    }.getOrNull()
                }
            } else {
                null
            }

        // Enriquece com keyshop sempre com substituição total — assim, se o keyshop ganhou,
        // deal.storeName = "Keyshop". filterToStoreLeader usa isso para saber se o keyshop
        // bateu a loja selecionada, excluindo corretamente o deal do resultado.
        deals = enrichWithKeyshop(deals, substituteStore = true)
        if (keyshopOnly) deals = deals.filter { it.storeName == KeyshopStore.LABEL }

        // Opção 1: quando há filtro de loja específica, mantém apenas jogos onde
        // a loja selecionada tem o menor preço (incluindo comparação com keyshop).
        if (nonKeyshopStoreIds.isNotEmpty() && deals.isNotEmpty()) {
            deals = filterToStoreLeader(deals, nonKeyshopStoreIds, filter, pricesDeferred?.await())
        }

        applyAtl(deals, atlDeferred.await())
    }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Deal> {
        val key = params.key ?: 0
        val offset = decodeOffset(key)
        val emptyCount = decodeEmptyCount(key)
        return try {
            ensurePrefsLoaded()

            val effectiveSort =
                when (filter.flagFilter) {
                    DealFlagFilter.LOWEST_STORE_PRICE -> "price"
                    else -> filter.sortBy
                }

            val keyshopOnly = filter.storeIds.singleOrNull() == KeyshopStore.ID
            val nonKeyshopStoreIds = filter.storeIds.filter { it != KeyshopStore.ID }.toSet()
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
                                    DealFlagFilter.HISTORICAL_LOW -> deal.deal.flag == ItadFlag.HISTORICAL_LOW
                                    // N = New historical low (novo menor preço histórico)
                                    DealFlagFilter.NEW_HISTORICAL_LOW -> deal.deal.flag == ItadFlag.NEW_HISTORICAL_LOW
                                    // S = Lowest store price
                                    DealFlagFilter.LOWEST_STORE_PRICE -> deal.deal.flag == ItadFlag.STORE_LOW
                                }
                            val shopAllowed = isShopAllowed(
                                shopName = deal.deal.shop.name,
                                drmName = deal.deal.drm.joinToString(", ") { it.name },
                                disabledStores = filter.disabledStores,
                            )
                            meetsDiscount && meetsMaxPrice && meetsMinPrice && meetsFlag && shopAllowed
                        }.map { it.toDomain() }
                }

            deals = enrichPage(deals, keyshopOnly, nonKeyshopStoreIds)

            deals = deals.filter { seenIds.add(it.id) }

            val nextOffset = offset + params.loadSize
            val newEmptyCount = if (deals.isEmpty()) emptyCount + 1 else 0
            val hasNextPage = response.hasMore && newEmptyCount < MAX_EMPTY_PAGES

            LoadResult.Page(
                data = deals,
                prevKey = if (offset == 0) null else encodeKey(maxOf(0, offset - params.loadSize), 0),
                nextKey = if (hasNextPage) encodeKey(nextOffset, newEmptyCount) else null,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "DealsPagingSource error at offset=$offset")
            LoadResult.Error(e)
        }
    }
}

/** Margem de 1% para considerar que a loja escolhida "empata" com o menor preço entre todas as lojas. */
private const val STORE_LEADER_TOLERANCE = 1.01
