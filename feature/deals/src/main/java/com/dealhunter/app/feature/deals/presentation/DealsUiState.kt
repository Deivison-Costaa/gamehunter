package com.dealhunter.app.feature.deals.presentation

import com.dealhunter.app.core.domain.model.Store
import com.dealhunter.app.core.domain.repository.DealsFilter
import com.dealhunter.app.core.ui.components.ViewMode

data class DealsUiState(
    val isItadConfigured: Boolean = false,
    val activeFilters: DealsFilter = DealsFilter(),
    val viewMode: ViewMode = ViewMode.GRID,
    val availableStores: List<Store> = emptyList(),
    val showFilterSheet: Boolean = false,
    val disabledStores: Set<String> = emptySet(),
    val keyshopEnabled: Boolean = true,
)
