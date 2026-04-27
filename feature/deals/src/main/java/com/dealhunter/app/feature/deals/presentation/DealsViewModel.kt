package com.dealhunter.app.feature.deals.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dealhunter.app.core.data.datastore.UserPreferencesDataStore
import com.dealhunter.app.core.domain.repository.ApiKeyRepository
import com.dealhunter.app.core.domain.repository.DealsFilter
import com.dealhunter.app.core.domain.usecase.GetDealsUseCase
import com.dealhunter.app.core.domain.usecase.GetStoresUseCase
import com.dealhunter.app.core.ui.components.ViewMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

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

        init {
            observeApiKeyStatus()
            loadStores()
            observeViewMode()
            observeKeyshopPreferences()
        }

        private fun observeViewMode() {
            viewModelScope.launch {
                userPreferences.getDealsViewMode().collect { mode ->
                    _uiState.update { it.copy(viewMode = ViewMode.valueOf(mode)) }
                }
            }
        }

        private fun observeApiKeyStatus() {
            viewModelScope.launch {
                apiKeyRepository.isItadConfigured().collect { configured ->
                    _uiState.update { it.copy(isItadConfigured = configured) }
                    if (configured) {
                        refreshDeals()
                    }
                }
            }
        }

        private fun loadStores() {
            viewModelScope.launch {
                try {
                    val stores = getStoresUseCase()
                    _uiState.update { it.copy(availableStores = stores) }
                } catch (e: Exception) {
                    Timber.e(e, "Failed to load stores")
                }
            }
        }

        private fun observeKeyshopPreferences() {
            viewModelScope.launch {
                userPreferences.getKeyshopEnabled().drop(1).collect {
                    if (_uiState.value.isItadConfigured) refreshDeals()
                }
            }
            viewModelScope.launch {
                userPreferences.getIgnoredKeyshopGameIds().drop(1).collect {
                    if (_uiState.value.isItadConfigured) refreshDeals()
                }
            }
        }

        private fun refreshDeals() {
            val deals = getDealsUseCase(_uiState.value.activeFilters)
            _uiState.update { it.copy(deals = deals) }
        }

        fun onFilterChanged(filter: DealsFilter) {
            _uiState.update { it.copy(activeFilters = filter, showFilterSheet = false) }
            refreshDeals()
        }

        fun onToggleViewMode() {
            val newMode = if (_uiState.value.viewMode == ViewMode.GRID) ViewMode.LIST else ViewMode.GRID
            _uiState.update { it.copy(viewMode = newMode) }
            viewModelScope.launch { userPreferences.saveDealsViewMode(newMode.name) }
        }

        fun onShowFilterSheet() = _uiState.update { it.copy(showFilterSheet = true) }

        fun onHideFilterSheet() = _uiState.update { it.copy(showFilterSheet = false) }
    }
