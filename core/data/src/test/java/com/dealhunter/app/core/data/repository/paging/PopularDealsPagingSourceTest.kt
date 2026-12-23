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
import com.dealhunter.app.core.network.dto.itad.ItadDealItemDto
import com.dealhunter.app.core.network.dto.itad.ItadPopularGameDto
import com.dealhunter.app.core.network.dto.itad.ItadPriceDto
import com.dealhunter.app.core.network.dto.itad.ItadShopRefDto
import com.dealhunter.app.core.network.service.GgDealsApiService
import com.dealhunter.app.core.network.service.ItadApiService
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** Testes do feed "Em alta": populares cruzados com preços e keyshop. */
class PopularDealsPagingSourceTest {
    private val itad = mockk<ItadApiService>()
    private val gg = mockk<GgDealsApiService>()
    private val dao = mockk<GameDao>()
    private val apiKeys = mockk<ApiKeyDataStore>()
    private val prefs = mockk<UserPreferencesDataStore>()

    private fun item(
        price: Double,
        currency: String = "BRL",
        shopId: Int = 61,
        shopName: String = "Steam",
        cut: Int = 50,
    ) = ItadDealItemDto(
        shop = ItadShopRefDto(shopId, shopName),
        price = ItadAmountDto(amount = price, currency = currency),
        regular = ItadAmountDto(amount = price * 2, currency = currency),
        cut = cut,
    )

    private fun populares(vararg ids: String) = ids.mapIndexed { i, id -> ItadPopularGameDto(i + 1, id, title = id) }

    private fun stub(ggKey: String? = "chave") {
        every { prefs.getKeyshopEnabled() } returns flowOf(true)
        every { prefs.getIgnoredKeyshopGameIds() } returns flowOf(emptySet())
        every { apiKeys.getGgDealsKey() } returns flowOf(ggKey)
        coEvery { itad.getHistoryLow(any(), any()) } returns emptyList()
        coEvery { dao.getByIds(any()) } returns emptyList()
        coEvery { dao.upsert(any()) } returns Unit
        coEvery { itad.getGameInfo(any()) } throws IllegalStateException("sem capa")
    }

    private fun source(filter: DealsFilter = DealsFilter()) = PopularDealsPagingSource(
        itadApiService = itad,
        filter = filter,
        gameDao = dao,
        ggDealsApiService = gg,
        apiKeyDataStore = apiKeys,
        userPreferencesDataStore = prefs,
    )

    private suspend fun PopularDealsPagingSource.carrega(page: Int? = null): PagingSource.LoadResult.Page<Int, Deal> {
        val resultado = load(PagingSource.LoadParams.Refresh(page, 20, false))
        return resultado as PagingSource.LoadResult.Page
    }

    @Test
    fun `popular com deal devolve o jogo ordenado pelo ranking`() = runTest {
        stub(ggKey = null)
        coEvery { itad.getMostPopular(any(), any()) } returns populares("a", "b")
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns
            listOf(ItadPriceDto("b", listOf(item(20.0))), ItadPriceDto("a", listOf(item(40.0), item(35.0, shopId = 35, shopName = "GOG"))))

        val pagina = source().carrega()

        assertEquals(listOf("a", "b"), pagina.data.map { it.id })
        assertEquals("GOG", pagina.data.first().storeName)
        assertEquals(35.0, pagina.data.first().salePrice, 0.001)
    }

    @Test
    fun `keyshop em dolar nao substitui a loja oficial em reais`() = runTest {
        stub()
        coEvery { itad.getMostPopular(any(), any()) } returns populares("a")
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns listOf(ItadPriceDto("a", listOf(item(49.9))))
        coEvery { dao.getByIds(any()) } returns listOf(GameEntity(id = "a", title = "Jogo a", coverUrl = "capa", steamAppId = 730))
        coEvery { gg.getPricesBySteamAppId(any(), any()) } returns
            GgDealsResponseDto(
                success = true,
                data = mapOf("730" to GgDealsGamePriceDto(prices = GgDealsPricesDto(currentKeyshops = "9.99", currency = "USD"))),
            )

        val deal = source().carrega().data.single()

        assertEquals("Steam", deal.storeName)
        assertEquals(49.9, deal.salePrice, 0.001)
    }

    @Test
    fun `lote popular menor que 50 encerra a paginacao`() = runTest {
        stub(ggKey = null)
        coEvery { itad.getMostPopular(any(), any()) } returns populares("a")
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns listOf(ItadPriceDto("a", listOf(item(40.0))))

        val pagina = source().carrega()

        assertNull(pagina.nextKey)
        assertNull(pagina.prevKey)
        assertNotNull(pagina.data.singleOrNull())
    }

    private fun cinquenta() = (1..50).map { ItadPopularGameDto(it, "g$it", title = "g$it") }

    @Test
    fun `lote de 50 sem nenhum deal valido nao encerra a paginacao`() = runTest {
        stub(ggKey = null)
        coEvery { itad.getMostPopular(any(), any()) } returns cinquenta()
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns emptyList()

        val pagina = source().carrega()

        assertNotNull("lote vazio ainda deve apontar para o próximo lote", pagina.nextKey)
    }

    @Test
    fun `depois de 8 lotes seguidos sem deal valido a paginacao encerra`() = runTest {
        stub(ggKey = null)
        coEvery { itad.getMostPopular(any(), any()) } returns cinquenta()
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns emptyList()

        val setima = source().carrega(page = 6 or (6 shl 20))
        val oitava = source().carrega(page = 7 or (7 shl 20))

        assertNotNull(setima.nextKey)
        assertNull(oitava.nextKey)
    }

    @Test
    fun `chave de continuacao carrega o lote seguinte mesmo vindo de lotes vazios`() = runTest {
        stub(ggKey = null)
        coEvery { itad.getMostPopular(any(), any()) } returns cinquenta()
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns emptyList()
        val primeira = source().carrega()

        source().carrega(page = primeira.nextKey)

        io.mockk.coVerify { itad.getMostPopular(offset = 50, limit = 50) }
    }

    @Test
    fun `jogo repetido em lotes seguintes nao aparece duas vezes na mesma lista`() = runTest {
        stub(ggKey = null)
        val lotes = listOf(cinquenta(), cinquenta())
        coEvery { itad.getMostPopular(any(), any()) } returnsMany lotes
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns
            listOf(ItadPriceDto("g1", listOf(item(40.0))), ItadPriceDto("g2", listOf(item(30.0))))
        val fonte = source()

        val primeira = fonte.carrega()
        val segunda = fonte.carrega(page = primeira.nextKey)

        assertEquals(listOf("g1", "g2"), primeira.data.map { it.id })
        assertEquals(emptyList<String>(), segunda.data.map { it.id })
    }
}
