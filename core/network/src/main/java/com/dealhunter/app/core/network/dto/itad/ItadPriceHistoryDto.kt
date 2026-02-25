package com.dealhunter.app.core.network.dto.itad

import kotlinx.serialization.Serializable

/** Response item from POST /games/prices/history/v1 */
@Serializable
data class ItadPriceHistoryResponseDto(
    val id: String = "",
    val history: List<ItadDealItemDto> = emptyList(),
)
