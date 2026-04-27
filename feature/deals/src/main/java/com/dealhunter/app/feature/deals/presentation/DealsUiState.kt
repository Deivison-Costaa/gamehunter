package com.dealhunter.app.feature.deals.presentation

import androidx.paging.PagingData
import com.dealhunter.app.core.domain.model.Deal
import com.dealhunter.app.core.domain.model.Store
import com.dealhunter.app.core.domain.repository.DealsFilter
import com.dealhunter.app.core.ui.components.ViewMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

data class DealsUiState(
    val isItadConfigured: Boolean = false,
    val deals: Flow<PagingData<Deal>> = emptyFlow(),
    val activeFilters: DealsFilter = DealsFilter(),
    val viewMode: ViewMode = ViewMode.GRID,
    val availableStores: List<Store> = emptyList(),
    val showFilterSheet: Boolean = false,
    val activeStoreName: String? = null,
)
