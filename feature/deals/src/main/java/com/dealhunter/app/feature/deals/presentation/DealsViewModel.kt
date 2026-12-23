package com.dealhunter.app.feature.deals.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.dealhunter.app.core.data.datastore.UserPreferencesDataStore
import com.dealhunter.app.core.data.util.isStoreNameAllowed
import com.dealhunter.app.core.domain.model.Deal
import com.dealhunter.app.core.domain.model.Store
import com.dealhunter.app.core.domain.pricing.KeyshopStore
import com.dealhunter.app.core.domain.repository.ApiKeyRepository
import com.dealhunter.app.core.domain.repository.DealsFilter
import com.dealhunter.app.core.domain.usecase.GetDealsUseCase
import com.dealhunter.app.core.domain.usecase.GetStoresUseCase
import com.dealhunter.app.core.ui.components.ViewMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DealsViewModel
    @Inject
    constructor(
        private val getDealsUseCase: GetDealsUseCase,
        private val getStoresUseCase: GetStoresUseCase,
        private val apiKeyRepository: ApiKeyRepository,
        private val userPreferences: UserPreferencesDataStore,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(DealsUiState())
        val uiState: StateFlow<DealsUiState> = _uiState.asStateFlow()

        // Backing field com todas as lojas da API — usado para re-filtrar quando as
        // configurações de plataforma mudam sem precisar fazer nova chamada de rede.
        private var allStores: List<Store> = emptyList()

        private val syncRevision = AtomicInteger(0)
        private val filtersFlow = MutableStateFlow<Pair<Int, DealsFilter?>>(0 to null)

        val deals: Flow<PagingData<Deal>> = filtersFlow
            .map { (_, filter) -> filter }
            .flatMapLatest { filter ->
                if (filter != null) getDealsUseCase(filter) else flowOf(PagingData.empty())
            }.cachedIn(viewModelScope)

        init {
            observeApiKeyStatus()
            loadStores()
            observeViewMode()
            observeKeyshopPreferences()
            observePlatformPreferences()
        }

        private fun observeViewMode() {
            viewModelScope.launch {
                userPreferences
                    .getDealsViewMode()
                    .catch { Timber.e(it, "DealsViewModel: erro ao observar viewMode") }
                    .collect { mode -> _uiState.update { it.copy(viewMode = ViewMode.fromName(mode)) } }
            }
        }

        private fun observeApiKeyStatus() {
            viewModelScope.launch {
                apiKeyRepository
                    .isItadConfigured()
                    .catch { Timber.e(it, "DealsViewModel: erro ao observar API key") }
                    .collect { configured ->
                        _uiState.update { it.copy(isItadConfigured = configured) }
                        if (configured) syncFilters()
                    }
            }
        }

        private fun loadStores() {
            viewModelScope.launch {
                try {
                    allStores = getStoresUseCase()
                    // Filtra imediatamente pelas configurações de plataforma atuais
                    _uiState.update { it.copy(availableStores = filterStores(allStores, it.disabledStores)) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Timber.e(e, "Failed to load stores")
                }
            }
        }

        /** Re-filtra a lista de lojas exibida no filtro baseado nas lojas desativadas. */
        private fun filterStores(
            stores: List<Store>,
            disabledStores: Set<String>,
        ): List<Store> = stores.filter { isStoreNameAllowed(it.name, disabledStores) }

        private fun observeKeyshopPreferences() {
            viewModelScope.launch {
                // Sem drop(1): lê o valor inicial para popular keyshopEnabled no estado
                userPreferences
                    .getKeyshopEnabled()
                    .catch { Timber.e(it, "DealsViewModel: erro ao observar keyshop") }
                    .collect { enabled ->
                        _uiState.update { state ->
                            val newFilters = if (!enabled && KeyshopStore.ID in state.activeFilters.storeIds) {
                                // Remove "keyshop" dos filtros ativos quando desativado em Settings
                                state.activeFilters.copy(storeIds = state.activeFilters.storeIds - KeyshopStore.ID)
                            } else {
                                state.activeFilters
                            }
                            state.copy(keyshopEnabled = enabled, activeFilters = newFilters)
                        }
                        if (_uiState.value.isItadConfigured) syncFilters()
                    }
            }
            viewModelScope.launch {
                userPreferences
                    .getIgnoredKeyshopGameIds()
                    .drop(1)
                    .catch { Timber.e(it, "DealsViewModel: erro ao observar ignoredKeyshop") }
                    .collect { if (_uiState.value.isItadConfigured) syncFilters() }
            }
        }

        private fun observePlatformPreferences() {
            viewModelScope.launch {
                userPreferences
                    .getDisabledStores()
                    .catch { Timber.e(it, "DealsViewModel: erro ao observar disabledStores") }
                    .collect { stores ->
                        // Re-filtra a lista de lojas disponíveis no filtro de Deals
                        // para não exibir lojas desativadas em Configurações → Lojas e Plataformas.
                        _uiState.update {
                            it.copy(
                                disabledStores = stores,
                                availableStores = filterStores(allStores, stores),
                            )
                        }
                        if (_uiState.value.isItadConfigured) syncFilters()
                    }
            }
        }

        private fun syncFilters() {
            if (_uiState.value.isItadConfigured) {
                val state = _uiState.value
                val filter = state.activeFilters.copy(disabledStores = state.disabledStores)
                filtersFlow.value = syncRevision.incrementAndGet() to filter
            }
        }

        fun onFilterChanged(filter: DealsFilter) {
            _uiState.update { it.copy(activeFilters = filter, showFilterSheet = false) }
            syncFilters()
        }

        fun onToggleViewMode() {
            val newMode = if (_uiState.value.viewMode == ViewMode.GRID) ViewMode.LIST else ViewMode.GRID
            _uiState.update { it.copy(viewMode = newMode) }
            viewModelScope.launch { userPreferences.saveDealsViewMode(newMode.name) }
        }

        fun onShowFilterSheet() = _uiState.update { it.copy(showFilterSheet = true) }

        fun onHideFilterSheet() = _uiState.update { it.copy(showFilterSheet = false) }
    }
