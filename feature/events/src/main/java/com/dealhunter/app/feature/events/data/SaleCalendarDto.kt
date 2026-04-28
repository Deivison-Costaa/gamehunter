package com.dealhunter.app.feature.events.data

import kotlinx.serialization.Serializable

@Serializable
internal data class SaleCalendarDto(
    val version: String,
    val lastUpdated: String,
    val source: String? = null,
    val events: List<SaleEventDto> = emptyList(),
)

@Serializable
internal data class SaleEventDto(
    val id: String,
    val name: String,
    val type: String,
    val platform: String,
    val startDate: String,
    val endDate: String,
    val emoji: String = "",
    val isMajor: Boolean = false,
)
