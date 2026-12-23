package com.dealhunter.app.core.data.repository

import com.dealhunter.app.core.data.database.dao.DealDao
import com.dealhunter.app.core.data.database.dao.GameDao
import com.dealhunter.app.core.data.database.entity.GameEntity
import com.dealhunter.app.core.data.datastore.ApiKeyDataStore
import com.dealhunter.app.core.data.datastore.UserPreferencesDataStore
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
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.IOException

class GameRepositoryImplTest {
    private val itad = mockk<ItadApiService>()
    private val gameDao = mockk<GameDao>(relaxed = true)

    private fun repo() = GameRepositoryImpl(
        itadApiService = itad,
        rawgApiService = mockk<RawgApiService>(),
        steamStoreApiService = mockk<SteamStoreApiService>(),
        steamApiService = mockk<SteamApiService>(),
        epicService = mockk<EpicFreeGamesApiService>(),
        f2pService = mockk<FreeToGameApiService>(),
        gamerPowerService = mockk<GamerPowerApiService>(),
        ggDealsApiService = mockk<GgDealsApiService>(),
        apiKeyDataStore = mockk<ApiKeyDataStore>(relaxed = true),
        gameDao = gameDao,
        dealDao = mockk<DealDao>(relaxed = true),
        userPreferences = mockk<UserPreferencesDataStore>(relaxed = true),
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
        coEvery { gameDao.getById("g1") } returns entity(cachedAt = System.currentTimeMillis())

        val jogo = repo().getGame("g1")

        assertEquals("Jogo em cache", jogo?.title)
        coVerify(exactly = 0) { itad.getGameInfo(any()) }
    }
}
