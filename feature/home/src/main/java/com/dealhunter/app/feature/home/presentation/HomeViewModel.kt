package com.dealhunter.app.feature.home.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dealhunter.app.core.data.datastore.UserPreferencesDataStore
import com.dealhunter.app.core.domain.model.Deal
import com.dealhunter.app.core.domain.model.UiState
import com.dealhunter.app.core.domain.repository.ApiKeyRepository
import com.dealhunter.app.core.domain.repository.GameRepository
import com.dealhunter.app.core.domain.util.suspendRunCatching
import com.dealhunter.app.core.network.error.toUserMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

private const val PAGE_SIZE = 10

@HiltViewModel
class HomeViewModel
    @Inject
    constructor(
        private val gameRepository: GameRepository,
        private val apiKeyRepository: ApiKeyRepository,
        private val userPreferences: UserPreferencesDataStore,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(HomeUiState())
        val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

        private var popularPage = 0
        private var newestPage = 0

        private var loadContentJob: Job? = null

        init {
            observeApiKeyStatus()
            loadContent()
            observeContentPreferences()
        }

        private fun observeApiKeyStatus() {
            viewModelScope.launch {
                apiKeyRepository
                    .isItadConfigured()
                    .catch { Timber.e(it, "HomeViewModel: erro ao observar API key") }
                    .collect { configured ->
                        _uiState.update { it.copy(isItadConfigured = configured) }
                        if (!configured) {
                            _uiState.update { state ->
                                state.copy(
                                    popularDeals = UiState.Locked,
                                    newestDeals = UiState.Locked,
                                )
                            }
                        }
                    }
            }
        }

        private fun observeContentPreferences() {
            viewModelScope.launch {
                userPreferences
                    .getKeyshopEnabled()
                    .drop(1)
                    .catch { Timber.e(it, "HomeViewModel: erro ao observar keyshop") }
                    .collect { loadContent() }
            }
            viewModelScope.launch {
                userPreferences
                    .getIgnoredKeyshopGameIds()
                    .drop(1)
                    .catch { Timber.e(it, "HomeViewModel: erro ao observar ignoredKeyshop") }
                    .collect { loadContent() }
            }
            viewModelScope.launch {
                userPreferences
                    .getDisabledStores()
                    .drop(1)
                    .catch { Timber.e(it, "HomeViewModel: erro ao observar disabledStores") }
                    .collect { loadContent() }
            }
        }

        fun loadContent() {
            loadContentJob?.cancel()
            loadContentJob =
                viewModelScope.launch {
                    _uiState.update { it.copy(isRefreshing = true) }
                    try {
                        val popularDeferred = async { loadDeals { gameRepository.getPopularDeals(PAGE_SIZE) } }
                        val newestDeferred = async { loadDeals { gameRepository.getNewestDeals(PAGE_SIZE) } }
                        val bannersDeferred =
                            async { suspendRunCatching { gameRepository.getSteamSaleBannerUrls() }.getOrDefault(emptyList()) }

                        _uiState.update { state ->
                            state.copy(
                                popularDeals = keepLocked(state, state.popularDeals, popularDeferred.await()),
                                newestDeals = keepLocked(state, state.newestDeals, newestDeferred.await()),
                                steamSaleBanners = bannersDeferred.await(),
                                isRefreshing = false,
                            )
                        }
                        popularPage = 1
                        newestPage = 1
                    } finally {
                        // Garante que isRefreshing volta para false mesmo quando o job é
                        // cancelado (loadContent chamado novamente) — evita loading infinito.
                        _uiState.update { if (it.isRefreshing) it.copy(isRefreshing = false) else it }
                    }
                }
        }

        fun loadMorePopular() = loadMoreSection(
            isLoading = { it.isLoadingMorePopular },
            setLoading = { state, v -> state.copy(isLoadingMorePopular = v) },
            currentDeals = { (it.popularDeals as? UiState.Success)?.data ?: emptyList() },
            page = { popularPage },
            fetch = { offset -> gameRepository.getPopularDeals(PAGE_SIZE, offset) },
            update = { state, deals -> state.copy(popularDeals = UiState.Success(deals)) },
            incrementPage = { popularPage++ },
        )

        fun loadMoreNewest() = loadMoreSection(
            isLoading = { it.isLoadingMoreNewest },
            setLoading = { state, v -> state.copy(isLoadingMoreNewest = v) },
            currentDeals = { (it.newestDeals as? UiState.Success)?.data ?: emptyList() },
            page = { newestPage },
            fetch = { offset -> gameRepository.getNewestDeals(PAGE_SIZE, offset) },
            update = { state, deals -> state.copy(newestDeals = UiState.Success(deals)) },
            incrementPage = { newestPage++ },
        )

        private fun loadMoreSection(
            isLoading: (HomeUiState) -> Boolean,
            setLoading: (HomeUiState, Boolean) -> HomeUiState,
            currentDeals: (HomeUiState) -> List<Deal>,
            page: () -> Int,
            fetch: suspend (offset: Int) -> List<Deal>,
            update: (HomeUiState, List<Deal>) -> HomeUiState,
            incrementPage: () -> Unit,
        ) {
            if (isLoading(_uiState.value) || _uiState.value.isRefreshing) return

            viewModelScope.launch {
                _uiState.update { setLoading(it, true) }
                try {
                    val offset = page() * PAGE_SIZE
                    val newDeals = fetch(offset)
                    if (newDeals.isNotEmpty()) {
                        val existing = currentDeals(_uiState.value)
                        val existingIds = existing.map { it.id }.toSet()
                        val unique = newDeals.filter { it.id !in existingIds }
                        if (unique.isNotEmpty()) {
                            _uiState.update { update(it, existing + unique) }
                            incrementPage()
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Timber.e(e, "Failed to load more deals")
                }
                _uiState.update { setLoading(it, false) }
            }
        }

        // Sem chave da ITAD a seção fica "bloqueada" (convite para configurar); um erro 401 da carga não pode
        // sobrescrever esse estado.
        private fun keepLocked(
            state: HomeUiState,
            current: UiState<List<Deal>>,
            loaded: UiState<List<Deal>>,
        ): UiState<List<Deal>> = if (!state.isItadConfigured && current is UiState.Locked) current else loaded

        private suspend fun loadDeals(fetch: suspend () -> List<Deal>): UiState<List<Deal>> = try {
            UiState.Success(fetch())
        } catch (e: CancellationException) {
            // Repropagar CancellationException — não é um erro de negócio, é cancelamento
            // estrutural do coroutine (ex.: loadContent() chamado novamente). Sem isso,
            // a exceção seria capturada como UiState.Error("Job was cancelled").
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Failed to load deals")
            UiState.Error(e.toUserMessage())
        }

        fun onRefresh() = loadContent()
    }
