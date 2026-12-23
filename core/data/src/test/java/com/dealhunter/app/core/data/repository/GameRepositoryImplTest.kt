package com.dealhunter.app.core.data.repository

import com.dealhunter.app.core.data.database.dao.DealDao
import com.dealhunter.app.core.data.database.dao.GameDao
import com.dealhunter.app.core.data.database.entity.GameEntity
import com.dealhunter.app.core.data.datastore.ApiKeyDataStore
import com.dealhunter.app.core.data.datastore.UserPreferencesDataStore
import com.dealhunter.app.core.network.dto.ggdeals.GgDealsGamePriceDto
import com.dealhunter.app.core.network.dto.ggdeals.GgDealsPricesDto
import com.dealhunter.app.core.network.dto.ggdeals.GgDealsResponseDto
import com.dealhunter.app.core.network.dto.itad.ItadAmountDto
import com.dealhunter.app.core.network.dto.itad.ItadDealItemDto
import com.dealhunter.app.core.network.dto.itad.ItadHistoryLowDto
import com.dealhunter.app.core.network.dto.itad.ItadHistoryLowItemDto
import com.dealhunter.app.core.network.dto.itad.ItadPopularGameDto
import com.dealhunter.app.core.network.dto.itad.ItadPriceDto
import com.dealhunter.app.core.network.dto.itad.ItadShopRefDto
import com.dealhunter.app.core.network.service.EpicFreeGamesApiService
import com.dealhunter.app.core.network.service.FreeToGameApiService
import com.dealhunter.app.core.network.service.GamerPowerApiService
import com.dealhunter.app.core.network.service.GgDealsApiService
import com.dealhunter.app.core.network.service.ItadApiService
import com.dealhunter.app.core.network.service.RawgApiService
import com.dealhunter.app.core.network.service.SteamApiService
import com.dealhunter.app.core.network.service.SteamStoreApiService
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class GameRepositoryImplTest {
    private val itad = mockk<ItadApiService>()
    private val gameDao = mockk<GameDao>(relaxed = true)
    private val apiKeys = mockk<ApiKeyDataStore>(relaxed = true)
    private val prefs = mockk<UserPreferencesDataStore>(relaxed = true)
    private val clock: Clock = Clock.fixed(Instant.parse("2026-05-01T10:00:00Z"), ZoneOffset.UTC)

    private fun repo(gg: GgDealsApiService = mockk<GgDealsApiService>()) = GameRepositoryImpl(
        itadApiService = itad,
        rawgApiService = mockk<RawgApiService>(),
        steamStoreApiService = mockk<SteamStoreApiService>(),
        steamApiService = mockk<SteamApiService>(),
        epicService = mockk<EpicFreeGamesApiService>(),
        f2pService = mockk<FreeToGameApiService>(),
        gamerPowerService = mockk<GamerPowerApiService>(),
        ggDealsApiService = gg,
        apiKeyDataStore = apiKeys,
        gameDao = gameDao,
        dealDao = mockk<DealDao>(relaxed = true),
        userPreferences = prefs,
        clock = clock,
    )

    private fun entity(cachedAt: Long) = GameEntity(id = "g1", title = "Jogo em cache", coverUrl = null, cachedAt = cachedAt)

    @Test
    fun `getGame sem cache e com falha de rede repassa a excecao para a tela mostrar erro`() = runTest {
        coEvery { gameDao.getById("g1") } returns null
        coEvery { itad.getGameInfo("g1") } throws IOException("sem rede")

        val erro = assertThrows(IOException::class.java) { runBlocking { repo().getGame("g1") } }

        assertEquals("sem rede", erro.message)
    }

    @Test
    fun `getGame com cache vencido e falha de rede devolve o cache`() = runTest {
        coEvery { gameDao.getById("g1") } returns entity(cachedAt = 1L)
        coEvery { itad.getGameInfo("g1") } throws IOException("sem rede")

        val jogo = repo().getGame("g1")

        assertEquals("Jogo em cache", jogo?.title)
    }

    @Test
    fun `getGame com cache valido nao chama a rede`() = runTest {
        coEvery { gameDao.getById("g1") } returns entity(cachedAt = clock.millis() - 1_000L)

        val jogo = repo().getGame("g1")

        assertEquals("Jogo em cache", jogo?.title)
        coVerify(exactly = 0) { itad.getGameInfo(any()) }
    }

    @Test
    fun `getPopularDeals devolve todos os deals do lote para a Home nao pular itens`() = runTest {
        val populares = (1..50).map { ItadPopularGameDto(it, "g$it", title = "g$it") }
        val precos =
            (1..25).map { n ->
                ItadPriceDto(
                    id = "g$n",
                    deals =
                        listOf(
                            ItadDealItemDto(
                                shop = ItadShopRefDto(61, "Steam"),
                                price = ItadAmountDto(amount = 10.0, currency = "BRL"),
                                regular = ItadAmountDto(amount = 20.0, currency = "BRL"),
                                cut = 50,
                            ),
                        ),
                )
            }
        every { apiKeys.getGgDealsKey() } returns flowOf(null)
        every { prefs.getDisabledStores() } returns flowOf(emptySet())
        coEvery { itad.getMostPopular(any(), any()) } returns populares
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns precos
        coEvery { itad.getHistoryLow(any(), any()) } returns emptyList()
        coEvery { gameDao.getById(any()) } returns GameEntity(id = "x", title = "x", coverUrl = "capa")

        val deals = repo().getPopularDeals(limit = 10, offset = 0)

        assertEquals(25, deals.size)
    }

    @Test
    fun `keyshop em lote resolve os appIds com uma unica consulta ao Room`() = runTest {
        val gg = mockk<GgDealsApiService>()
        every { apiKeys.getGgDealsKey() } returns flowOf("chave")
        coEvery { gameDao.getByIds(any()) } returns
            listOf(
                GameEntity(id = "g1", title = "Um", coverUrl = null, steamAppId = 10),
                GameEntity(id = "g2", title = "Dois", coverUrl = null, steamAppId = 20),
                GameEntity(id = "g3", title = "Tres", coverUrl = null, steamAppId = 30),
            )
        coEvery { gg.getPricesBySteamAppId(any(), any()) } returns
            GgDealsResponseDto(
                success = true,
                data =
                    mapOf(
                        "10" to GgDealsGamePriceDto(prices = GgDealsPricesDto(currentKeyshops = "9.90", currency = "BRL")),
                        "30" to GgDealsGamePriceDto(prices = GgDealsPricesDto(currentKeyshops = "30.00", currency = "BRL")),
                    ),
            )

        val r = repo(gg).getKeyshopPricesBatch(listOf("g1", "g2", "g3"))

        assertEquals(setOf("g1", "g3"), r.keys)
        assertEquals(9.90, r.getValue("g1").currentPrice, 0.0)
        coVerify(exactly = 1) { gameDao.getByIds(any()) }
        coVerify(exactly = 0) { gameDao.getById(any()) }
    }

    @Test
    fun `jogo sem steamAppId no Room busca no ITAD sem travar os demais`() = runTest {
        val gg = mockk<GgDealsApiService>()
        every { apiKeys.getGgDealsKey() } returns flowOf("chave")
        coEvery { gameDao.getByIds(any()) } returns listOf(GameEntity(id = "g1", title = "Um", coverUrl = null, steamAppId = 10))
        coEvery { itad.getGameInfo("g2") } throws IOException("sem rede")
        coEvery { gg.getPricesBySteamAppId(any(), any()) } returns
            GgDealsResponseDto(
                success = true,
                data = mapOf("10" to GgDealsGamePriceDto(prices = GgDealsPricesDto(currentKeyshops = "9.90", currency = "BRL"))),
            )

        val r = repo(gg).getKeyshopPricesBatch(listOf("g1", "g2"))

        assertEquals(setOf("g1"), r.keys)
    }

    private fun low(
        id: String,
        preco: Double,
        loja: String = "Steam",
    ) = ItadHistoryLowDto(
        id,
        ItadHistoryLowItemDto(shop = ItadShopRefDto(61, loja), price = ItadAmountDto(amount = preco, currency = "BRL"), cut = 80),
    )

    @Test
    fun `menor preco historico em lote usa blocos de 50 ids`() = runTest {
        val ids = (1..120).map { "g$it" }
        coEvery { itad.getHistoryLow(any(), any()) } answers { secondArg<List<String>>().map { low(it, 10.0) } }

        val r = repo().getAllTimeLowBatch(ids)

        assertEquals(120, r.size)
        assertEquals(10.0, r.getValue("g1")!!.price, 0.0)
        coVerify(exactly = 3) { itad.getHistoryLow(any(), any()) }
    }

    @Test
    fun `bloco que falha fica fora do mapa e os demais seguem`() = runTest {
        val ids = (1..60).map { "g$it" }
        coEvery { itad.getHistoryLow(any(), match { "g1" in it }) } throws IOException("sem rede")
        coEvery { itad.getHistoryLow(any(), match { "g51" in it }) } answers { secondArg<List<String>>().map { low(it, 5.0) } }

        val r = repo().getAllTimeLowBatch(ids)

        assertEquals((51..60).map { "g$it" }.toSet(), r.keys)
    }

    @Test
    fun `jogo sem menor preco historico entra no mapa como nulo`() = runTest {
        coEvery { itad.getHistoryLow(any(), any()) } returns listOf(ItadHistoryLowDto("g1", null))

        val r = repo().getAllTimeLowBatch(listOf("g1"))

        assertEquals(mapOf("g1" to null), r)
    }
}
