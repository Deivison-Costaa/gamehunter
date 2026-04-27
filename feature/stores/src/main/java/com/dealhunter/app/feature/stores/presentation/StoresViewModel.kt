package com.dealhunter.app.feature.stores.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dealhunter.app.core.domain.model.Store
import com.dealhunter.app.core.domain.model.UiState
import com.dealhunter.app.core.domain.usecase.GetStoresUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class StoresViewModel
    @Inject
    constructor(
        private val getStoresUseCase: GetStoresUseCase,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(StoresUiState())
        val uiState: StateFlow<StoresUiState> = _uiState.asStateFlow()

        init {
            loadStores()
        }

        fun onRefresh() = loadStores()

        fun onSortModeChanged(mode: SortMode) {
            _uiState.update { current ->
                val resorted =
                    when (val state = current.stores) {
                        is UiState.Success -> UiState.Success(state.data.applySort(mode))
                        else -> state
                    }
                current.copy(sortMode = mode, stores = resorted)
            }
        }

        private fun loadStores() {
            viewModelScope.launch {
                _uiState.update { it.copy(isRefreshing = true) }

                val result = runCatching { getStoresUseCase() }
                val mode = _uiState.value.sortMode

                _uiState.update {
                    it.copy(
                        stores =
                            result.fold(
                                onSuccess = { stores -> UiState.Success(stores.applySort(mode)) },
                                onFailure = { e ->
                                    Timber.e(e, "getStores failed")
                                    UiState.Error(e.message ?: "Erro ao carregar lojas")
                                },
                            ),
                        isRefreshing = false,
                    )
                }
            }
        }

        private fun List<Store>.applySort(mode: SortMode): List<Store> = when (mode) {
            SortMode.POPULAR -> sortedByDescending { it.dealsCount }
            SortMode.ALPHABETICAL -> sortedBy { it.name.lowercase() }
        }
    }
