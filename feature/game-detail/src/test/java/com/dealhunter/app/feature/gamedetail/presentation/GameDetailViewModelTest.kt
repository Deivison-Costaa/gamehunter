package com.dealhunter.app.feature.gamedetail.presentation

import androidx.lifecycle.SavedStateHandle
import com.dealhunter.app.core.data.datastore.UserPreferencesDataStore
import com.dealhunter.app.core.domain.model.Game
import com.dealhunter.app.core.domain.repository.GameRepository
import com.dealhunter.app.core.domain.repository.HltbRepository
import com.dealhunter.app.core.domain.repository.MyListRepository
import com.dealhunter.app.core.domain.repository.ProtonDbRepository
import com.dealhunter.app.core.domain.repository.SteamPlayersRepository
import com.dealhunter.app.core.domain.repository.TwitchRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GameDetailViewModelTest {
    private val gameRepository = mockk<GameRepository>(relaxed = true)
    private val myListRepository = mockk<MyListRepository>(relaxed = true)
    private val userPreferences = mockk<UserPreferencesDataStore>(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { userPreferences.getDisabledStores() } returns flowOf(emptySet())
        every { userPreferences.getIgnoredKeyshopGameIds() } returns flowOf(emptySet())
        every { myListRepository.getSavedGames() } returns emptyFlow()
        coEvery { gameRepository.getGameCachedOnly(any()) } returns null
        coEvery { gameRepository.getGamePrices(any()) } returns emptyList()
        coEvery { gameRepository.getPriceHistory(any()) } returns emptyList()
        coEvery { gameRepository.getSubscriptions(any()) } returns emptyList()
        coEvery { gameRepository.getBundles(any()) } returns emptyList()
        coEvery { gameRepository.getAllTimeLow(any(), any(), any()) } returns null
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = GameDetailViewModel(
        savedStateHandle = SavedStateHandle(mapOf("gameId" to "game-1")),
        gameRepository = gameRepository,
        myListRepository = myListRepository,
        userPreferences = userPreferences,
        hltbRepository = mockk<HltbRepository>(relaxed = true),
        protonDbRepository = mockk<ProtonDbRepository>(relaxed = true),
        twitchRepository = mockk<TwitchRepository>(relaxed = true),
        steamPlayersRepository = mockk<SteamPlayersRepository>(relaxed = true),
    )

    @Test
    fun `falha inesperada em getGame vira estado de erro e nao derruba o app`() = runTest(UnconfinedTestDispatcher()) {
        coEvery { gameRepository.getGame(any()) } throws IllegalStateException("falha inesperada")

        val vm = viewModel()

        val estado = vm.uiState.value
        assertFalse(estado.isLoading)
        assertEquals("Não foi possível carregar os dados. Tente de novo.", estado.error)
    }

    @Test
    fun `carga bem sucedida preenche o jogo e limpa o carregamento`() = runTest(UnconfinedTestDispatcher()) {
        val jogo = mockk<Game>(relaxed = true)
        coEvery { gameRepository.getGame(any()) } returns jogo

        val vm = viewModel()

        val estado = vm.uiState.value
        assertFalse(estado.isLoading)
        assertNull(estado.error)
        assertEquals(jogo, estado.game)
    }
}
