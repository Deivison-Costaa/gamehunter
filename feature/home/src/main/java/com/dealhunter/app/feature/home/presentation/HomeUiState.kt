package com.dealhunter.app.feature.home.presentation

import com.dealhunter.app.core.domain.model.Deal
import com.dealhunter.app.core.domain.model.UiState

data class HomeUiState(
    val isItadConfigured: Boolean = false,
    val heroDeals: UiState<List<Deal>> = UiState.Loading,
    val popularDeals: UiState<List<Deal>> = UiState.Loading,
    val newestDeals: UiState<List<Deal>> = UiState.Loading,
    val lowestPriceDeals: UiState<List<Deal>> = UiState.Loading,
    val atlDeals: UiState<List<Deal>> = UiState.Loading,
    val isRefreshing: Boolean = false,
    // Pagination: tracks whether more items can be loaded
    val isLoadingMorePopular: Boolean = false,
    val isLoadingMoreHero: Boolean = false,
    val isLoadingMoreNewest: Boolean = false,
    val isLoadingMoreLowest: Boolean = false,
    val isLoadingMoreAtl: Boolean = false,
)
