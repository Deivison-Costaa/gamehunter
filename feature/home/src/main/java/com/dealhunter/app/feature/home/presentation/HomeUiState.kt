package com.dealhunter.app.feature.home.presentation

import com.dealhunter.app.core.domain.model.Deal
import com.dealhunter.app.core.domain.model.UiState

data class HomeUiState(
    val isItadConfigured: Boolean = false,
    val heroDeals: UiState<List<Deal>> = UiState.Loading,
    val newestDeals: UiState<List<Deal>> = UiState.Loading,
    val lowestPriceDeals: UiState<List<Deal>> = UiState.Loading,
    val atlDeals: UiState<List<Deal>> = UiState.Loading,
    val isRefreshing: Boolean = false,
)
