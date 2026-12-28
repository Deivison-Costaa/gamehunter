package com.dealhunter.app.core.network.dto.itad

import kotlinx.serialization.Serializable

/** Response item from POST /games/prices/v3 */
@Serializable
data class ItadPriceDto(
    val id: String,
    val deals: List<ItadDealItemDto> = emptyList(),
    val historyLow: ItadHistoryLowAggregateDto? = null,
)

/** Agregados de menor preço retornados em `historyLow` por /games/prices/v3. */
@Serializable
data class ItadHistoryLowAggregateDto(
    val all: ItadAmountDto? = null,
    val y1: ItadAmountDto? = null,
    val m3: ItadAmountDto? = null,
)
