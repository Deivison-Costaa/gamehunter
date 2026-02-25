package com.dealhunter.app.core.network.dto.itad

import kotlinx.serialization.Serializable

/** Response item from POST /games/storelow/v2 */
@Serializable
data class ItadStoreLowResponseDto(
    val id: String = "",
    val lows: List<ItadStoreLowItemDto> = emptyList(),
)

@Serializable
data class ItadStoreLowItemDto(
    val shop: ItadShopRefDto = ItadShopRefDto(),
    val price: ItadAmountDto = ItadAmountDto(),
    val regular: ItadAmountDto = ItadAmountDto(),
    val cut: Int = 0,
    val timestamp: String? = null,
)
