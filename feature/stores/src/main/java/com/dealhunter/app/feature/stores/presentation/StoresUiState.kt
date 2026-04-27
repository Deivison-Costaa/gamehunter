package com.dealhunter.app.feature.stores.presentation

import com.dealhunter.app.core.domain.model.Store
import com.dealhunter.app.core.domain.model.UiState

data class StoresUiState(
    val stores: UiState<List<Store>> = UiState.Loading,
    val sortMode: SortMode = SortMode.POPULAR,
    val isRefreshing: Boolean = false,
)

enum class SortMode { POPULAR, ALPHABETICAL }
