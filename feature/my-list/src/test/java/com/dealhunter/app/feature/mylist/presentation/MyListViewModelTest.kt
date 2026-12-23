package com.dealhunter.app.feature.mylist.presentation

import com.dealhunter.app.core.data.datastore.UserPreferencesDataStore
import com.dealhunter.app.core.domain.model.AlertType
import com.dealhunter.app.core.domain.model.Price
import com.dealhunter.app.core.domain.model.PriceAlert
import com.dealhunter.app.core.domain.model.SavedGame
import com.dealhunter.app.core.domain.repository.GameRepository
import com.dealhunter.app.core.domain.repository.MyListRepository
import com.dealhunter.app.core.domain.repository.PriceAlertRepository
import com.dealhunter.app.core.domain.usecase.CheckPriceAlertsUseCase
import com.dealhunter.app.core.domain.usecase.GetStoresUseCase
import com.dealhunter.app.core.ui.components.ViewMode
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class MyListViewModelTest {
    private val myListRepository = mockk<MyListRepository>(relaxed = true)
    private val priceAlertRepository = mockk<PriceAlertRepository>(relaxed = true)
    private val gameRepository = mockk<GameRepository>(relaxed = true)
    private val userPreferences = mockk<UserPreferencesDataStore>(relaxed = true)
    private val getStores = mockk<GetStoresUseCase>(relaxed = true)
    private val agora = Instant.parse("2026-05-01T12:00:00Z")
    private val clock: Clock = Clock.fixed(agora, ZoneOffset.UTC)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { priceAlertRepository.getGlobalAlert() } returns flowOf(null)
        every { priceAlertRepository.getAllGameAlerts() } returns flowOf(emptyList())
        every { userPreferences.getMyListViewMode() } returns flowOf("GRID")
        every { userPreferences.getMyListSortField() } returns flowOf("DISCOUNT")
        every { userPreferences.getMyListSortDirection() } returns flowOf("DESCENDING")
        every { userPreferences.getKeyshopEnabled() } returns flowOf(true)
        every { userPreferences.getDisabledStores() } returns flowOf(emptySet())
        coEvery { getStores() } returns emptyList()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun price(
        atual: Double,
        cut: Int,
        loja: String = "Steam",
    ) = Price(current = atual, regular = 100.0, cut = cut, storeName = loja, storeId = "61", url = "")

    private fun jogo(
        id: String,
        titulo: String,
        vararg precos: Price,
        atualizadoHa: Long = 1,
    ) = SavedGame(
        id = id,
        gameId = id,
        title = titulo,
        coverUrl = null,
        prices = precos.toList(),
        savedAt = agora,
        pricesUpdatedAt = agora.minusSeconds(atualizadoHa * 3600),
    )

    private fun viewModel(jogos: Flow<List<SavedGame>>): MyListViewModel {
        every { myListRepository.getSavedGames() } returns jogos
        return MyListViewModel(
            myListRepository,
            priceAlertRepository,
            CheckPriceAlertsUseCase(),
            getStores,
            gameRepository,
            userPreferences,
            clock,
        )
    }

    @Test
    fun `lista chega ordenada por desconto decrescente por padrao`() = runTest(UnconfinedTestDispatcher()) {
        val vm =
            viewModel(
                flowOf(
                    listOf(
                        jogo("a", "Alfa", price(80.0, 20)),
                        jogo("b", "Beta", price(30.0, 70)),
                        jogo("c", "Gama", price(50.0, 50)),
                    ),
                ),
            )

        assertEquals(
            listOf("b", "c", "a"),
            vm.uiState.value.games
                .map { it.gameId },
        )
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun `trocar para ordem alfabetica crescente reordena sem perder jogos`() = runTest(UnconfinedTestDispatcher()) {
        val vm =
            viewModel(
                flowOf(listOf(jogo("b", "beta", price(30.0, 70)), jogo("a", "Alfa", price(80.0, 20)), jogo("c", "Gama", price(50.0, 50)))),
            )

        vm.onSortChanged(SortField.ALPHABETICAL, SortDirection.ASCENDING)

        assertEquals(
            listOf("Alfa", "beta", "Gama"),
            vm.uiState.value.games
                .map { it.title },
        )
    }

    @Test
    fun `alerta de preco maximo marca so os jogos que o atingiram`() = runTest(UnconfinedTestDispatcher()) {
        every { priceAlertRepository.getAllGameAlerts() } returns
            flowOf(listOf(PriceAlert("a", AlertType.MAX_PRICE, 40.0, emptyList(), true, agora)))
        val vm =
            viewModel(
                flowOf(listOf(jogo("a", "Alfa", price(35.0, 65)), jogo("b", "Beta", price(35.0, 65)))),
            )

        assertEquals(setOf("a"), vm.uiState.value.matchingAlertGameIds)
    }

    @Test
    fun `modo de exibicao salvo invalido volta para grade`() = runTest(UnconfinedTestDispatcher()) {
        every { userPreferences.getMyListViewMode() } returns flowOf("VALOR_QUE_NAO_EXISTE")

        val vm = viewModel(flowOf(emptyList()))

        assertEquals(ViewMode.GRID, vm.uiState.value.viewMode)
    }

    @Test
    fun `falha ao ler a lista vira mensagem e encerra o carregamento`() = runTest(UnconfinedTestDispatcher()) {
        val vm = viewModel(flow { throw IOException("sem disco") })

        val state = vm.uiState.value
        assertFalse(state.isLoading)
        assertNotNull(state.error)
    }

    @Test
    fun `ao abrir so atualiza jogos com preco vencido ou vazio, em lote`() = runTest(UnconfinedTestDispatcher()) {
        val lista =
            listOf(
                jogo("fresco", "Fresco", price(10.0, 10), atualizadoHa = 1),
                jogo("velho", "Velho", price(10.0, 10), atualizadoHa = 30),
                jogo("vazio", "Vazio", atualizadoHa = 1),
            )
        coEvery { gameRepository.getGamePricesBatch(any()) } returns emptyMap()

        viewModel(flowOf(lista))

        coVerify(exactly = 1) { gameRepository.getGamePricesBatch(match { it.toSet() == setOf("velho", "vazio") }) }
    }

    @Test
    fun `puxar para atualizar renova todos os jogos mesmo os frescos`() = runTest(UnconfinedTestDispatcher()) {
        val lista = listOf(jogo("a", "A", price(10.0, 10)), jogo("b", "B", price(10.0, 10)))
        coEvery { gameRepository.getGamePricesBatch(any()) } returns emptyMap()
        val vm = viewModel(flowOf(lista))

        vm.onRefresh()

        coVerify(exactly = 1) { gameRepository.getGamePricesBatch(match { it.toSet() == setOf("a", "b") }) }
        assertFalse(vm.uiState.value.isRefreshing)
        assertTrue(vm.uiState.value.games.size == 2)
    }
}
