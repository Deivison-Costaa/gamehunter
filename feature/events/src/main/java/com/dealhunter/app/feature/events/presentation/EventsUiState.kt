package com.dealhunter.app.feature.events.presentation

import com.dealhunter.app.core.domain.model.SaleEvent

data class EventsUiState(
    val isLoading: Boolean = true,
    val ongoing: List<SaleEvent> = emptyList(),
    val upcoming: List<SaleEvent> = emptyList(),
    val recent: List<SaleEvent> = emptyList(),
)
