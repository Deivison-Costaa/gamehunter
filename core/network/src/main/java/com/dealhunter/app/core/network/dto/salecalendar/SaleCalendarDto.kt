package com.dealhunter.app.core.network.dto.salecalendar

import kotlinx.serialization.Serializable

@Serializable
data class SaleCalendarDto(
    val version: String,
    val lastUpdated: String,
    val source: String? = null,
    val events: List<SaleEventDto> = emptyList(),
)

@Serializable
data class SaleEventDto(
    val id: String,
    val name: String,
    val type: String,
    val platform: String,
    val startDate: String,
    val endDate: String,
    val emoji: String = "",
    val isMajor: Boolean = false,
)
