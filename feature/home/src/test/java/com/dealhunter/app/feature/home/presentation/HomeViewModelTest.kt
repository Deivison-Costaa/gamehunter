package com.dealhunter.app.feature.home.presentation

import com.dealhunter.app.core.data.datastore.UserPreferencesDataStore
import com.dealhunter.app.core.domain.model.Deal
import com.dealhunter.app.core.domain.model.UiState
import com.dealhunter.app.core.domain.repository.ApiKeyRepository
import com.dealhunter.app.core.domain.repository.GameRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private val gameRepository = mockk<GameRepository>(relaxed = true)
    private val apiKeyRepository = mockk<ApiKeyRepository>(relaxed = true)
    private val userPreferences = mockk<UserPreferencesDataStore>(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { apiKeyRepository.isItadConfigured() } returns flowOf(true)
        every { userPreferences.getKeyshopEnabled() } returns flowOf(true)
        every { userPreferences.getIgnoredKeyshopGameIds() } returns flowOf(emptySet())
        every { userPreferences.getDisabledStores() } returns flowOf(emptySet())
        coEvery { gameRepository.getSteamSaleBannerUrls() } returns emptyList()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun deal(id: String) = Deal(
        id = id,
        gameId = id,
        title = "Jogo $id",
        coverUrl = null,
        salePrice = 10.0,
        normalPrice = 20.0,
        savings = 50,
        storeName = "Steam",
        storeId = "61",
        dealUrl = "",
    )

    private fun viewModel() = HomeViewModel(gameRepository, apiKeyRepository, userPreferences)

    @Test
    fun `carrega populares e novidades quando a chave da ITAD esta configurada`() = runTest(UnconfinedTestDispatcher()) {
        coEvery { gameRepository.getPopularDeals(any(), any()) } returns listOf(deal("p1"))
        coEvery { gameRepository.getNewestDeals(any(), any()) } returns listOf(deal("n1"), deal("n2"))

        val state = viewModel().uiState.value

        assertEquals(listOf("p1"), (state.popularDeals as UiState.Success).data.map { it.id })
        assertEquals(2, (state.newestDeals as UiState.Success).data.size)
        assertFalse(state.isRefreshing)
    }

    @Test
    fun `sem chave da ITAD as secoes ficam bloqueadas`() = runTest(UnconfinedTestDispatcher()) {
        every { apiKeyRepository.isItadConfigured() } returns flowOf(false)
        coEvery { gameRepository.getPopularDeals(any(), any()) } returns emptyList()
        coEvery { gameRepository.getNewestDeals(any(), any()) } returns emptyList()

        val state = viewModel().uiState.value

        assertTrue(state.popularDeals is UiState.Locked)
        assertTrue(state.newestDeals is UiState.Locked)
    }

    @Test
    fun `ao configurar a chave e atualizar a Home sai do estado bloqueado`() = runTest(UnconfinedTestDispatcher()) {
        val configurada = kotlinx.coroutines.flow.MutableStateFlow(false)
        every { apiKeyRepository.isItadConfigured() } returns configurada
        coEvery { gameRepository.getPopularDeals(any(), any()) } returns listOf(deal("p1"))
        coEvery { gameRepository.getNewestDeals(any(), any()) } returns listOf(deal("n1"))
        val vm = viewModel()
        assertTrue(vm.uiState.value.popularDeals is UiState.Locked)

        configurada.value = true
        vm.onRefresh()

        assertTrue(vm.uiState.value.popularDeals is UiState.Success)
    }

    @Test
    fun `falha de rede vira mensagem para o usuario sem derrubar a outra secao`() = runTest(UnconfinedTestDispatcher()) {
        coEvery { gameRepository.getPopularDeals(any(), any()) } throws IOException("sem rede")
        coEvery { gameRepository.getNewestDeals(any(), any()) } returns listOf(deal("n1"))

        val state = viewModel().uiState.value

        val erro = state.popularDeals as UiState.Error
        assertTrue(erro.message, erro.message.contains("internet"))
        assertTrue(state.newestDeals is UiState.Success)
        assertFalse(state.isRefreshing)
    }

    @Test
    fun `carregar mais acrescenta sem duplicar jogos ja exibidos`() = runTest(UnconfinedTestDispatcher()) {
        coEvery { gameRepository.getPopularDeals(any(), 0) } returns listOf(deal("a"), deal("b"))
        coEvery { gameRepository.getNewestDeals(any(), any()) } returns emptyList()
        coEvery { gameRepository.getPopularDeals(any(), 10) } returns listOf(deal("b"), deal("c"))
        val vm = viewModel()

        vm.loadMorePopular()

        val ids = (vm.uiState.value.popularDeals as UiState.Success).data.map { it.id }
        assertEquals(listOf("a", "b", "c"), ids)
        assertFalse(vm.uiState.value.isLoadingMorePopular)
    }

    @Test
    fun `falha ao carregar mais mantem a lista e libera o botao`() = runTest(UnconfinedTestDispatcher()) {
        coEvery { gameRepository.getPopularDeals(any(), 0) } returns listOf(deal("a"))
        coEvery { gameRepository.getNewestDeals(any(), any()) } returns emptyList()
        coEvery { gameRepository.getPopularDeals(any(), 10) } throws IOException("sem rede")
        val vm = viewModel()

        vm.loadMorePopular()

        assertEquals(1, (vm.uiState.value.popularDeals as UiState.Success).data.size)
        assertFalse(vm.uiState.value.isLoadingMorePopular)
    }
}
