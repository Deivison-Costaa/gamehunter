package com.dealhunter.app.feature.home.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dealhunter.app.core.domain.model.Deal
import com.dealhunter.app.core.domain.model.UiState
import com.dealhunter.app.core.domain.repository.ApiKeyRepository
import com.dealhunter.app.core.domain.repository.GameRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

private const val PAGE_SIZE = 10

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val gameRepository: GameRepository,
    private val apiKeyRepository: ApiKeyRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    // Track loaded page counts per section
    private var heroPage = 0
    private var popularPage = 0
    private var newestPage = 0
    private var lowestPage = 0
    private var atlPage = 0

    private var loadContentJob: Job? = null

    init {
        observeApiKeyStatus()
        loadContent()
    }

    private fun observeApiKeyStatus() {
        viewModelScope.launch {
            apiKeyRepository.isItadConfigured().collect { configured ->
                _uiState.update { it.copy(isItadConfigured = configured) }
                if (!configured) {
                    _uiState.update { state ->
                        state.copy(
                            heroDeals = UiState.Locked,
                            popularDeals = UiState.Locked,
                            newestDeals = UiState.Locked,
                            lowestPriceDeals = UiState.Locked,
                            atlDeals = UiState.Locked,
                        )
                    }
                }
            }
        }
    }

    fun loadContent() {
        loadContentJob?.cancel()
        loadContentJob = viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }

            val heroDeferred = async { loadDeals { gameRepository.getTopDeals(PAGE_SIZE) } }
            val popularDeferred = async { loadDeals { gameRepository.getPopularDeals(PAGE_SIZE) } }
            val newestDeferred = async { loadDeals { gameRepository.getNewestDeals(PAGE_SIZE) } }
            val lowestPriceDeferred = async { loadDeals { gameRepository.getLowestPriceDeals(PAGE_SIZE) } }
            val atlDeferred = async { loadDeals { gameRepository.getAllTimeLowDeals(PAGE_SIZE * 2) } }

            _uiState.update { state ->
                state.copy(
                    heroDeals = heroDeferred.await(),
                    popularDeals = popularDeferred.await(),
                    newestDeals = newestDeferred.await(),
                    lowestPriceDeals = lowestPriceDeferred.await(),
                    atlDeals = atlDeferred.await(),
                    isRefreshing = false,
                )
            }
            // Reset page counters only after content has loaded
            heroPage = 1
            popularPage = 1
            newestPage = 1
            lowestPage = 1
            atlPage = 1
        }
    }

    fun loadMoreHero() = loadMoreSection(
        isLoading = { it.isLoadingMoreHero },
        setLoading = { state, v -> state.copy(isLoadingMoreHero = v) },
        currentDeals = { (it.heroDeals as? UiState.Success)?.data ?: emptyList() },
        page = { heroPage },
        fetch = { offset -> gameRepository.getTopDeals(PAGE_SIZE, offset) },
        update = { state, deals -> state.copy(heroDeals = UiState.Success(deals)) },
        incrementPage = { heroPage++ },
    )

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

    fun loadMoreLowest() = loadMoreSection(
        isLoading = { it.isLoadingMoreLowest },
        setLoading = { state, v -> state.copy(isLoadingMoreLowest = v) },
        currentDeals = { (it.lowestPriceDeals as? UiState.Success)?.data ?: emptyList() },
        page = { lowestPage },
        fetch = { offset -> gameRepository.getLowestPriceDeals(PAGE_SIZE, offset) },
        update = { state, deals -> state.copy(lowestPriceDeals = UiState.Success(deals)) },
        incrementPage = { lowestPage++ },
    )

    fun loadMoreAtl() = loadMoreSection(
        isLoading = { it.isLoadingMoreAtl },
        setLoading = { state, v -> state.copy(isLoadingMoreAtl = v) },
        currentDeals = { (it.atlDeals as? UiState.Success)?.data ?: emptyList() },
        page = { atlPage },
        fetch = { offset -> gameRepository.getAllTimeLowDeals(PAGE_SIZE, offset) },
        update = { state, deals -> state.copy(atlDeals = UiState.Success(deals)) },
        incrementPage = { atlPage++ },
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
            } catch (e: Exception) {
                Timber.e(e, "Failed to load more deals")
            }
            _uiState.update { setLoading(it, false) }
        }
    }

    private suspend fun loadDeals(fetch: suspend () -> List<Deal>): UiState<List<Deal>> = try {
        UiState.Success(fetch())
    } catch (e: Exception) {
        Timber.e(e, "Failed to load deals")
        UiState.Error(e.message ?: "Erro")
    }

    fun onRefresh() = loadContent()
}
