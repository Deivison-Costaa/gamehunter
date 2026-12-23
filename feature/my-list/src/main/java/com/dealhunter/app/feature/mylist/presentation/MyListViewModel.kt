package com.dealhunter.app.feature.mylist.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dealhunter.app.core.data.datastore.UserPreferencesDataStore
import com.dealhunter.app.core.data.util.applyPublisherInferenceToPrices
import com.dealhunter.app.core.data.util.isShopAllowed
import com.dealhunter.app.core.domain.model.Price
import com.dealhunter.app.core.domain.model.PriceAlert
import com.dealhunter.app.core.domain.model.SavedGame
import com.dealhunter.app.core.domain.model.Store
import com.dealhunter.app.core.domain.pricing.KeyshopStore
import com.dealhunter.app.core.domain.pricing.discountPercent
import com.dealhunter.app.core.domain.repository.GameRepository
import com.dealhunter.app.core.domain.repository.MyListRepository
import com.dealhunter.app.core.domain.repository.PriceAlertRepository
import com.dealhunter.app.core.domain.usecase.CheckPriceAlertsUseCase
import com.dealhunter.app.core.domain.usecase.GetStoresUseCase
import com.dealhunter.app.core.network.error.toUserMessage
import com.dealhunter.app.core.ui.components.ViewMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.Clock
import javax.inject.Inject

enum class SortField { DISCOUNT, PRICE, ALPHABETICAL }

enum class SortDirection { ASCENDING, DESCENDING }

data class AlertDialogState(
    val gameId: String?, // null = alerta global
    val gameTitle: String?,
    val currentAlert: PriceAlert?,
)

data class MyListUiState(
    val games: List<SavedGame> = emptyList(),
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val error: String? = null,
    val globalAlert: PriceAlert? = null,
    val gameAlerts: Map<String, PriceAlert> = emptyMap(),
    val matchingAlertGameIds: Set<String> = emptySet(),
    val alertDialogState: AlertDialogState? = null,
    val stores: List<Store> = emptyList(),
    val viewMode: ViewMode = ViewMode.GRID,
    val sortField: SortField = SortField.DISCOUNT,
    val sortDirection: SortDirection = SortDirection.DESCENDING,
    val showSortMenu: Boolean = false,
    val keyshopEnabled: Boolean = true,
    val disabledStores: Set<String> = emptySet(),
)

private val PRICE_STALE_THRESHOLD_MS = 24 * 60 * 60 * 1000L // 24h

@HiltViewModel
class MyListViewModel
    @Inject
    constructor(
        private val myListRepository: MyListRepository,
        private val priceAlertRepository: PriceAlertRepository,
        private val checkPriceAlertsUseCase: CheckPriceAlertsUseCase,
        private val getStoresUseCase: GetStoresUseCase,
        private val gameRepository: GameRepository,
        private val userPreferences: UserPreferencesDataStore,
        private val clock: Clock,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(MyListUiState())
        val uiState: StateFlow<MyListUiState> = _uiState.asStateFlow()

        init {
            observeData()
            loadStores()
            refreshStalePrices()
            observeViewMode()
            observeSort()
            observeKeyshopEnabled()
            observeDisabledStores()
        }

        // Refiltra os preços em cache (SavedGameEntity.prices) quando o usuário toggla uma loja
        // em Configurações. Sem isso, a tela continua mostrando preços de lojas desativadas até
        // o próximo PriceAlertWorker rodar e popular o cache filtrado.
        private fun observeDisabledStores() {
            viewModelScope.launch {
                userPreferences
                    .getDisabledStores()
                    .catch { Timber.e(it, "MyListViewModel: erro ao observar disabledStores") }
                    .collect { disabled ->
                        val current = _uiState.value
                        val refiltered = applyStoreFilterToSavedGames(current.games, disabled)
                        val sorted = sortGames(refiltered, current.sortField, current.sortDirection, current.keyshopEnabled)
                        val matchingIds = computeMatchingIds(
                            games = sorted,
                            globalAlert = current.globalAlert,
                            gameAlertsMap = current.gameAlerts,
                            keyshopEnabled = current.keyshopEnabled,
                        )
                        _uiState.update {
                            it.copy(
                                disabledStores = disabled,
                                games = sorted,
                                matchingAlertGameIds = matchingIds,
                            )
                        }
                    }
            }
        }

        // Aplica isShopAllowed + applyPublisherInferenceToPrices a cada SavedGame.prices,
        // buscando publisher do cache local (GameDao via getGameCachedOnly) em paralelo.
        // Cobre cenários onde o cache tem preços de lojas que o usuário desativou
        // depois do Worker rodar.
        private suspend fun applyStoreFilterToSavedGames(
            games: List<SavedGame>,
            disabledStores: Set<String>,
        ): List<SavedGame> {
            if (disabledStores.isEmpty() || games.isEmpty()) return games
            return coroutineScope {
                games
                    .map { game ->
                        async {
                            val publisher = runCatching {
                                gameRepository.getGameCachedOnly(game.gameId)?.publisher ?: ""
                            }.getOrDefault("")
                            val filtered = game.prices.filter {
                                isShopAllowed(it.storeName, it.drm, disabledStores)
                            }
                            val withInference = applyPublisherInferenceToPrices(
                                prices = filtered,
                                publisher = publisher,
                                disabledStores = disabledStores,
                            )
                            game.copy(prices = withInference)
                        }
                    }.awaitAll()
            }
        }

        private fun observeViewMode() {
            viewModelScope.launch {
                userPreferences
                    .getMyListViewMode()
                    .catch { Timber.e(it, "MyListViewModel: erro ao observar viewMode") }
                    .collect { mode ->
                        val viewMode = runCatching { ViewMode.valueOf(mode) }.getOrDefault(ViewMode.GRID)
                        _uiState.update { it.copy(viewMode = viewMode) }
                    }
            }
        }

        private fun observeKeyshopEnabled() {
            viewModelScope.launch {
                userPreferences
                    .getKeyshopEnabled()
                    .catch { Timber.e(it, "MyListViewModel: erro ao observar keyshopEnabled") }
                    .collect { enabled ->
                        _uiState.update { state ->
                            state.copy(
                                keyshopEnabled = enabled,
                                games = sortGames(state.games, state.sortField, state.sortDirection, enabled),
                            )
                        }
                    }
            }
        }

        private fun observeSort() {
            viewModelScope.launch {
                userPreferences
                    .getMyListSortField()
                    .catch { Timber.e(it, "MyListViewModel: erro ao observar sortField") }
                    .collect { field ->
                        val sortField = runCatching { SortField.valueOf(field) }.getOrDefault(SortField.DISCOUNT)
                        _uiState.update { state ->
                            state.copy(
                                sortField = sortField,
                                games = sortGames(state.games, sortField, state.sortDirection, state.keyshopEnabled),
                            )
                        }
                    }
            }
            viewModelScope.launch {
                userPreferences
                    .getMyListSortDirection()
                    .catch { Timber.e(it, "MyListViewModel: erro ao observar sortDirection") }
                    .collect { direction ->
                        val sortDirection = runCatching { SortDirection.valueOf(direction) }.getOrDefault(SortDirection.DESCENDING)
                        _uiState.update { state ->
                            state.copy(
                                sortDirection = sortDirection,
                                games = sortGames(state.games, state.sortField, sortDirection, state.keyshopEnabled),
                            )
                        }
                    }
            }
        }

        private fun observeData() {
            // Fluxo principal: sempre define isLoading = false ao emitir
            viewModelScope.launch {
                myListRepository
                    .getSavedGames()
                    .catch { e ->
                        Timber.e(e, "Erro ao carregar jogos")
                        _uiState.update { it.copy(isLoading = false, error = e.toUserMessage()) }
                    }.collect { games ->
                        val current = _uiState.value
                        val filtered = applyStoreFilterToSavedGames(games, current.disabledStores)
                        val sorted = sortGames(filtered, current.sortField, current.sortDirection, current.keyshopEnabled)
                        val matchingIds = computeMatchingIds(
                            games = sorted,
                            globalAlert = current.globalAlert,
                            gameAlertsMap = current.gameAlerts,
                            keyshopEnabled = current.keyshopEnabled,
                        )
                        _uiState.update {
                            it.copy(
                                games = sorted,
                                isLoading = false,
                                matchingAlertGameIds = matchingIds,
                            )
                        }
                    }
            }

            // Fluxo secundário: alertas — não bloqueia o carregamento principal
            viewModelScope.launch {
                combine(
                    priceAlertRepository.getGlobalAlert(),
                    priceAlertRepository.getAllGameAlerts(),
                ) { globalAlert, gameAlertsList ->
                    globalAlert to gameAlertsList.associateBy { it.gameId }
                }.catch { e -> Timber.e(e, "Erro ao observar alertas") }
                    .collect { (globalAlert, gameAlertsMap) ->
                        _uiState.update { state ->
                            val matchingIds =
                                computeMatchingIds(
                                    games = state.games,
                                    globalAlert = globalAlert,
                                    gameAlertsMap = gameAlertsMap,
                                    keyshopEnabled = state.keyshopEnabled,
                                )
                            state.copy(
                                globalAlert = globalAlert,
                                gameAlerts = gameAlertsMap,
                                matchingAlertGameIds = matchingIds,
                            )
                        }
                    }
            }
        }

        private fun computeMatchingIds(
            games: List<SavedGame>,
            globalAlert: PriceAlert?,
            gameAlertsMap: Map<String, PriceAlert>,
            keyshopEnabled: Boolean,
        ): Set<String> = games
            .filter { game ->
                val alert = gameAlertsMap[game.gameId] ?: globalAlert ?: return@filter false
                checkPriceAlertsUseCase(game.pricesWithKeyshop(keyshopEnabled), alert).isNotEmpty()
            }.map { it.gameId }
            .toSet()

        private fun SavedGame.pricesWithKeyshop(keyshopEnabled: Boolean): List<Price> {
            if (!keyshopEnabled) return prices
            val kp = keyshopPrice ?: return prices
            if (ignoreKeyshopFromBestPrice) return prices
            // Guard de moeda: só inclui keyshop se a moeda for compatível com os preços regulares.
            // Comparar keyshop USD com threshold BRL do alerta MAX_PRICE causaria falsos positivos
            // (badge de alerta ativo no card mesmo sem o preço ter sido atingido em BRL).
            val regularCurrency = prices.firstOrNull()?.currency ?: "BRL"
            val ksoCurrency = keyshopCurrency ?: "BRL"
            if (ksoCurrency != regularCurrency) return prices
            // Usa o mesmo `regular` que o card exibe: da loja mais barata (minByOrNull current)
            // para que cut do alerta seja consistente com o % mostrado no card
            val cheapestRegular = prices.minByOrNull { it.current }?.regular ?: 0.0
            val regular =
                if (cheapestRegular > 0) {
                    cheapestRegular
                } else {
                    prices.firstOrNull { it.regular > 0 }?.regular ?: kp
                }
            val cut = discountPercent(kp, regular)
            return prices +
                Price(
                    current = kp,
                    regular = regular,
                    cut = cut,
                    storeName = KeyshopStore.LABEL,
                    storeId = KeyshopStore.ID,
                    url = "",
                    currency = keyshopCurrency ?: "BRL",
                )
        }

        fun onRefresh() {
            viewModelScope.launch {
                _uiState.update { it.copy(isRefreshing = true) }
                refreshStalePricesInternal(forceAll = true)
                _uiState.update { it.copy(isRefreshing = false) }
            }
        }

        private fun refreshStalePrices() {
            viewModelScope.launch { refreshStalePricesInternal(forceAll = false) }
        }

        private suspend fun refreshStalePricesInternal(forceAll: Boolean) {
            val games =
                runCatching { myListRepository.getSavedGames().first() }.getOrNull()
                    ?: return

            val now = clock.millis()
            val idsToRefresh =
                if (forceAll) {
                    games.map { it.gameId }
                } else {
                    games
                        .filter { game ->
                            val updatedAt = game.pricesUpdatedAt?.toEpochMilli() ?: 0L
                            game.prices.isEmpty() || (now - updatedAt) > PRICE_STALE_THRESHOLD_MS
                        }.map { it.gameId }
                }

            if (idsToRefresh.isEmpty()) return

            runCatching {
                val batchPrices = gameRepository.getGamePricesBatch(idsToRefresh)
                batchPrices.forEach { (gameId, prices) ->
                    if (prices.isNotEmpty()) {
                        myListRepository.savePriceSnapshot(gameId, prices)
                    }
                }
                // Atualizar allTimeLow para jogos refreshed
                idsToRefresh.forEach { gameId ->
                    runCatching {
                        // withWindows=false: o card da MyList não exibe last1YearLow/last3MonthsLow
                        // e o serializador os descarta — evita N chamadas extras a /games/prices/v3.
                        val atl = gameRepository.getAllTimeLow(gameId, withWindows = false)
                        myListRepository.saveAllTimeLow(gameId, atl)
                    }
                }
            }.onFailure { Timber.e(it, "Erro ao atualizar preços em batch") }

            // Atualizar preços de keyshop (GG.deals) com o mesmo ciclo do ITAD
            if (!_uiState.value.keyshopEnabled) return
            runCatching {
                val keyshopPrices = gameRepository.getKeyshopPricesBatch(idsToRefresh)
                keyshopPrices.forEach { (gameId, keyshopPrice) ->
                    myListRepository.updateKeyshopPrice(gameId, keyshopPrice.currentPrice, keyshopPrice.currency)
                }
                // Limpar keyshop de jogos que não retornaram preço (jogo saiu de keyshop)
                val updatedIds = keyshopPrices.keys
                idsToRefresh.filter { it !in updatedIds }.forEach { gameId ->
                    val current = runCatching { myListRepository.getSavedGame(gameId) }.getOrNull()
                    if (current?.keyshopPrice != null) {
                        myListRepository.updateKeyshopPrice(gameId, null, null)
                    }
                }
            }.onFailure { Timber.e(it, "Erro ao atualizar preços de keyshop em batch") }
        }

        private fun loadStores() {
            viewModelScope.launch {
                runCatching { getStoresUseCase() }
                    .onSuccess { stores -> _uiState.update { it.copy(stores = stores) } }
                    .onFailure { Timber.e(it, "Erro ao carregar lojas") }
            }
        }

        fun onSortChanged(
            field: SortField,
            direction: SortDirection,
        ) {
            _uiState.update { state ->
                state.copy(
                    sortField = field,
                    sortDirection = direction,
                    showSortMenu = false,
                    games = sortGames(state.games, field, direction, state.keyshopEnabled),
                )
            }
            viewModelScope.launch { userPreferences.saveMyListSort(field.name, direction.name) }
        }

        fun onToggleSortMenu() {
            _uiState.update { it.copy(showSortMenu = !it.showSortMenu) }
        }

        fun onDismissSortMenu() {
            _uiState.update { it.copy(showSortMenu = false) }
        }

        fun onToggleViewMode() {
            val newMode = if (_uiState.value.viewMode == ViewMode.GRID) ViewMode.LIST else ViewMode.GRID
            _uiState.update { it.copy(viewMode = newMode) }
            viewModelScope.launch { userPreferences.saveMyListViewMode(newMode.name) }
        }

        private fun sortGames(
            games: List<SavedGame>,
            field: SortField,
            direction: SortDirection,
            keyshopEnabled: Boolean = _uiState.value.keyshopEnabled,
        ): List<SavedGame> {
            val comparator: Comparator<SavedGame> =
                when (field) {
                    SortField.DISCOUNT ->
                        compareBy { game ->
                            val cheapestStore = game.prices.minByOrNull { it.current }
                            val currencyOk = cheapestStore == null ||
                                game.keyshopCurrency == null ||
                                game.keyshopCurrency == cheapestStore.currency
                            val kp = game.keyshopPrice?.takeIf {
                                keyshopEnabled && !game.ignoreKeyshopFromBestPrice && currencyOk
                            }
                            if (kp != null && (cheapestStore == null || kp < cheapestStore.current)) {
                                val regular = cheapestStore?.regular ?: kp
                                discountPercent(kp, regular)
                            } else {
                                cheapestStore?.cut ?: 0
                            }
                        }
                    SortField.PRICE ->
                        compareBy { game ->
                            val cheapestStore = game.prices.minByOrNull { it.current }
                            val currencyOk = cheapestStore == null ||
                                game.keyshopCurrency == null ||
                                game.keyshopCurrency == cheapestStore.currency
                            val kp = game.keyshopPrice?.takeIf {
                                keyshopEnabled && !game.ignoreKeyshopFromBestPrice && currencyOk
                            }
                            if (kp != null && (cheapestStore == null || kp < cheapestStore.current)) {
                                kp
                            } else {
                                cheapestStore?.current ?: -1.0
                            }
                        }
                    SortField.ALPHABETICAL -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.title }
                }
            return if (direction == SortDirection.DESCENDING) {
                games.sortedWith(comparator.reversed())
            } else {
                games.sortedWith(comparator)
            }
        }

        fun deleteGame(gameId: String) {
            viewModelScope.launch {
                runCatching { myListRepository.deleteGame(gameId) }
                    .onFailure { Timber.e(it, "delete failed for $gameId") }
            }
        }

        fun openGlobalAlertDialog() {
            _uiState.update { state ->
                state.copy(
                    alertDialogState =
                        AlertDialogState(
                            gameId = null,
                            gameTitle = null,
                            currentAlert = state.globalAlert,
                        ),
                )
            }
        }

        fun openGameAlertDialog(
            gameId: String,
            gameTitle: String,
        ) {
            _uiState.update { state ->
                state.copy(
                    alertDialogState =
                        AlertDialogState(
                            gameId = gameId,
                            gameTitle = gameTitle,
                            currentAlert = state.gameAlerts[gameId],
                        ),
                )
            }
        }

        fun dismissAlertDialog() {
            _uiState.update { it.copy(alertDialogState = null) }
        }

        fun saveAlert(alert: PriceAlert) {
            viewModelScope.launch {
                runCatching {
                    if (alert.gameId.isEmpty()) {
                        priceAlertRepository.saveGlobalAlert(alert)
                    } else {
                        priceAlertRepository.saveGameAlert(alert)
                    }
                }.onFailure { Timber.e(it, "Erro ao salvar alerta") }
                dismissAlertDialog()
            }
        }

        fun deleteAlert(gameId: String?) {
            viewModelScope.launch {
                runCatching {
                    if (gameId == null || gameId.isEmpty()) {
                        priceAlertRepository.clearGlobalAlert()
                    } else {
                        priceAlertRepository.deleteGameAlert(gameId)
                    }
                }.onFailure { Timber.e(it, "Erro ao remover alerta") }
                dismissAlertDialog()
            }
        }
    }
