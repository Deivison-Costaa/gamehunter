package com.dealhunter.app.core.network.dto.itad

import kotlinx.serialization.Serializable

/** Response item from POST /games/subs/v1 */
@Serializable
data class ItadSubsResponseDto(
    val id: String = "",
    val subs: List<ItadSubItemDto> = emptyList(),
)

@Serializable
data class ItadSubItemDto(
    val id: String = "",
    val name: String = "",
    val leaving: String? = null,  // ISO-8601 date when leaving the service
)
