package com.dealhunter.app.core.network.dto.itad

import kotlinx.serialization.Serializable

/** Response item from POST /games/prices/v3 */
@Serializable
data class ItadPriceDto(
    val id: String,
    val deals: List<ItadDealItemDto> = emptyList(),
)
