package com.dealhunter.app.core.data.repository.paging

import androidx.paging.PagingSource
import com.dealhunter.app.core.data.database.dao.GameDao
import com.dealhunter.app.core.data.database.entity.GameEntity
import com.dealhunter.app.core.data.datastore.ApiKeyDataStore
import com.dealhunter.app.core.data.datastore.UserPreferencesDataStore
import com.dealhunter.app.core.domain.model.Deal
import com.dealhunter.app.core.domain.repository.DealsFilter
import com.dealhunter.app.core.network.dto.ggdeals.GgDealsGamePriceDto
import com.dealhunter.app.core.network.dto.ggdeals.GgDealsPricesDto
import com.dealhunter.app.core.network.dto.ggdeals.GgDealsResponseDto
import com.dealhunter.app.core.network.dto.itad.ItadAmountDto
import com.dealhunter.app.core.network.dto.itad.ItadDealDto
import com.dealhunter.app.core.network.dto.itad.ItadDealItemDto
import com.dealhunter.app.core.network.dto.itad.ItadDealsResponseDto
import com.dealhunter.app.core.network.dto.itad.ItadHistoryLowDto
import com.dealhunter.app.core.network.dto.itad.ItadHistoryLowItemDto
import com.dealhunter.app.core.network.dto.itad.ItadPriceDto
import com.dealhunter.app.core.network.dto.itad.ItadShopRefDto
import com.dealhunter.app.core.network.service.GgDealsApiService
import com.dealhunter.app.core.network.service.ItadApiService
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Testes de caracterização e de correção do feed de Deals (aba Ofertas). */
class DealsPagingSourceTest {
    private val itad = mockk<ItadApiService>()
    private val gg = mockk<GgDealsApiService>()
    private val dao = mockk<GameDao>()
    private val apiKeys = mockk<ApiKeyDataStore>()
    private val prefs = mockk<UserPreferencesDataStore>()

    private fun shop(
        id: Int,
        name: String,
    ) = ItadShopRefDto(id = id, name = name)

    private fun item(
        price: Double,
        currency: String = "BRL",
        regular: Double = 100.0,
        cut: Int = 50,
        shopId: Int = 61,
        shopName: String = "Steam",
        flag: String? = null,
    ) = ItadDealItemDto(
        shop = shop(shopId, shopName),
        price = ItadAmountDto(amount = price, currency = currency),
        regular = ItadAmountDto(amount = regular, currency = currency),
        cut = cut,
        flag = flag,
    )

    private fun dealDto(
        id: String,
        item: ItadDealItemDto,
    ) = ItadDealDto(id = id, title = "Jogo $id", deal = item)

    private fun response(
        vararg deals: ItadDealDto,
        count: Int = deals.size,
        offset: Int = 0,
    ) = ItadDealsResponseDto(list = deals.toList(), count = count, offset = offset)

    private fun ggPrice(
        steamAppId: Int,
        keyshop: String,
        currency: String,
    ) = GgDealsResponseDto(
        success = true,
        data =
            mapOf(
                steamAppId.toString() to
                    GgDealsGamePriceDto(prices = GgDealsPricesDto(currentKeyshops = keyshop, currency = currency)),
            ),
    )

    private fun stubPrefs(ggKey: String? = "chave") {
        every { prefs.getKeyshopEnabled() } returns flowOf(true)
        every { prefs.getIgnoredKeyshopGameIds() } returns flowOf(emptySet())
        every { apiKeys.getGgDealsKey() } returns flowOf(ggKey)
        coEvery { itad.getHistoryLow(any(), any()) } returns emptyList()
        coEvery { dao.getByIds(any()) } returns emptyList()
    }

    private fun source(
        filter: DealsFilter = DealsFilter(),
        withKeyshop: Boolean = true,
    ) = DealsPagingSource(
        itadApiService = itad,
        filter = filter,
        pageSize = 20,
        ggDealsApiService = if (withKeyshop) gg else null,
        gameDao = if (withKeyshop) dao else null,
        apiKeyDataStore = apiKeys,
        userPreferencesDataStore = prefs,
    )

    private suspend fun DealsPagingSource.carrega(key: Int? = null): PagingSource.LoadResult.Page<Int, Deal> {
        val resultado = load(PagingSource.LoadParams.Refresh(key, 20, false))
        return resultado as PagingSource.LoadResult.Page
    }

    @Test
    fun `pagina simples devolve os deals mapeados e a proxima chave quando ha mais`() = runTest {
        stubPrefs()
        coEvery { itad.getDeals(any(), any(), any(), any(), any(), any()) } returns
            response(dealDto("a", item(50.0)), dealDto("b", item(30.0, shopId = 16, shopName = "Epic Game Store")), count = 100)

        val pagina = source().carrega()

        assertEquals(listOf("a", "b"), pagina.data.map { it.id })
        assertEquals("Steam", pagina.data[0].storeName)
        assertNull(pagina.prevKey)
        assertNotNull(pagina.nextKey)
    }

    @Test
    fun `desconto minimo filtra os deals abaixo do limite`() = runTest {
        stubPrefs()
        coEvery { itad.getDeals(any(), any(), any(), any(), any(), any()) } returns
            response(dealDto("a", item(50.0, cut = 50)), dealDto("b", item(90.0, cut = 10)))

        val pagina = source(DealsFilter(minDiscount = 40)).carrega()

        assertEquals(listOf("a"), pagina.data.map { it.id })
    }

    @Test
    fun `paginas vazias consecutivas encerram a paginacao so depois de 8`() = runTest {
        stubPrefs()
        coEvery { itad.getDeals(any(), any(), any(), any(), any(), any()) } returns
            response(dealDto("a", item(90.0, cut = 10)), count = 1000)
        val filtro = DealsFilter(minDiscount = 40)

        val setima = source(filtro).carrega(key = 6 shl 20)
        val oitava = source(filtro).carrega(key = 7 shl 20)

        assertTrue(setima.data.isEmpty())
        assertNotNull("com 7 vazias ainda deve haver próxima página", setima.nextKey)
        assertNull("a 8ª vazia consecutiva encerra", oitava.nextKey)
    }

    @Test
    fun `keyshop em reais mais barato substitui a loja e vira Keyshop`() = runTest {
        stubPrefs()
        coEvery { itad.getDeals(any(), any(), any(), any(), any(), any()) } returns response(dealDto("a", item(99.9, regular = 199.8)))
        coEvery { dao.getByIds(any()) } returns listOf(GameEntity(id = "a", title = "Jogo a", coverUrl = null, steamAppId = 730))
        coEvery { gg.getPricesBySteamAppId(any(), any()) } returns ggPrice(730, "59.90", "BRL")

        val deal = source().carrega().data.single()

        assertEquals("Keyshop", deal.storeName)
        assertEquals(59.90, deal.salePrice, 0.001)
    }

    @Test
    fun `keyshop em dolar nao substitui o preco da loja oficial em reais`() = runTest {
        stubPrefs()
        coEvery { itad.getDeals(any(), any(), any(), any(), any(), any()) } returns response(dealDto("a", item(49.9, regular = 99.8)))
        coEvery { dao.getByIds(any()) } returns listOf(GameEntity(id = "a", title = "Jogo a", coverUrl = null, steamAppId = 730))
        coEvery { gg.getPricesBySteamAppId(any(), any()) } returns ggPrice(730, "9.99", "USD")

        val deal = source().carrega().data.single()

        assertEquals("Steam", deal.storeName)
        assertEquals(49.9, deal.salePrice, 0.001)
        assertFalse(deal.isHotDeal)
    }

    @Test
    fun `preco igual ao minimo historico marca ATL e menor que o minimo marca HOT`() = runTest {
        stubPrefs(ggKey = null)
        coEvery { itad.getDeals(any(), any(), any(), any(), any(), any()) } returns
            response(dealDto("a", item(40.0)), dealDto("b", item(30.0)), dealDto("c", item(80.0)))

        fun low(
            id: String,
            preco: Double,
        ) = ItadHistoryLowDto(id, ItadHistoryLowItemDto(price = ItadAmountDto(amount = preco, currency = "BRL")))
        coEvery { itad.getHistoryLow(any(), any()) } returns listOf(low("a", 40.0), low("b", 35.0), low("c", 50.0))

        val deals = source().carrega().data.associateBy { it.id }

        assertTrue(deals.getValue("a").isAllTimeLow)
        assertTrue(deals.getValue("b").isHotDeal)
        assertFalse(deals.getValue("c").isHotDeal || deals.getValue("c").isAllTimeLow)
    }

    private fun prices(
        id: String,
        vararg itens: ItadDealItemDto,
    ) = ItadPriceDto(id = id, deals = itens.toList())

    @Test
    fun `filtro de loja mantem o jogo quando a loja escolhida tem o menor preco`() = runTest {
        stubPrefs(ggKey = null)
        coEvery { itad.getDeals(any(), any(), any(), any(), any(), any()) } returns response(dealDto("a", item(40.0)))
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns
            listOf(prices("a", item(40.0, shopId = 61), item(55.0, shopId = 35, shopName = "GOG")))

        val pagina = source(DealsFilter(storeIds = listOf("61"))).carrega()

        assertEquals(listOf("a"), pagina.data.map { it.id })
    }

    @Test
    fun `filtro de loja busca precos e minimo historico em paralelo e nao em sequencia`() = runTest {
        stubPrefs(ggKey = null)
        coEvery { itad.getDeals(any(), any(), any(), any(), any(), any()) } returns response(dealDto("a", item(40.0)))
        coEvery { itad.getHistoryLow(any(), any()) } coAnswers {
            delay(1_000)
            emptyList()
        }
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } coAnswers {
            delay(1_000)
            listOf(prices("a", item(40.0, shopId = 61)))
        }

        val pagina = source(DealsFilter(storeIds = listOf("61"))).carrega()

        assertEquals(listOf("a"), pagina.data.map { it.id })
        assertEquals("as duas chamadas devem se sobrepor", 1_000L, currentTime)
    }

    @Test
    fun `falha ao buscar precos de todas as lojas mantem a pagina como veio`() = runTest {
        stubPrefs(ggKey = null)
        coEvery { itad.getDeals(any(), any(), any(), any(), any(), any()) } returns response(dealDto("a", item(40.0)))
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } throws java.io.IOException("sem rede")

        val pagina = source(DealsFilter(storeIds = listOf("61"))).carrega()

        assertEquals(listOf("a"), pagina.data.map { it.id })
    }

    @Test
    fun `filtro de loja exclui o jogo quando outra loja em reais e mais barata`() = runTest {
        stubPrefs(ggKey = null)
        coEvery { itad.getDeals(any(), any(), any(), any(), any(), any()) } returns response(dealDto("a", item(60.0)))
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns
            listOf(prices("a", item(60.0, shopId = 61), item(40.0, shopId = 35, shopName = "GOG")))

        val pagina = source(DealsFilter(storeIds = listOf("61"))).carrega()

        assertTrue(pagina.data.isEmpty())
    }

    @Test
    fun `filtro de loja ignora precos em outra moeda ao comparar`() = runTest {
        stubPrefs(ggKey = null)
        coEvery { itad.getDeals(any(), any(), any(), any(), any(), any()) } returns response(dealDto("a", item(60.0)))
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns
            listOf(prices("a", item(60.0, shopId = 61), item(5.0, currency = "USD", shopId = 35, shopName = "GOG")))

        val pagina = source(DealsFilter(storeIds = listOf("61"))).carrega()

        assertEquals("US\$ 5,00 não pode vencer R\$ 60,00", listOf("a"), pagina.data.map { it.id })
    }

    @Test
    fun `comparacao por loja pede os precos com cupom para bater com os do feed`() = runTest {
        stubPrefs(ggKey = null)
        coEvery { itad.getDeals(any(), any(), any(), any(), any(), any()) } returns response(dealDto("a", item(40.0)))
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns listOf(prices("a", item(40.0)))

        source(DealsFilter(storeIds = listOf("61"))).carrega()

        coVerify { itad.getPrices(any(), any(), any(), vouchers = true, any()) }
    }

    @Test
    fun `jogo repetido em paginas seguintes nao aparece duas vezes na mesma lista`() = runTest {
        stubPrefs(ggKey = null)
        coEvery { itad.getDeals(any(), any(), any(), any(), any(), any()) } returnsMany
            listOf(
                response(dealDto("a", item(40.0)), dealDto("b", item(30.0)), count = 100),
                response(dealDto("b", item(30.0)), dealDto("c", item(20.0)), count = 100),
            )
        val fonte = source()

        val primeira = fonte.carrega()
        val segunda = fonte.carrega(key = primeira.nextKey)

        assertEquals(listOf("a", "b"), primeira.data.map { it.id })
        assertEquals(listOf("c"), segunda.data.map { it.id })
    }
}
