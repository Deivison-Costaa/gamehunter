package com.dealhunter.app.core.network.dto.itad

import kotlinx.serialization.Serializable

/** Item in the response from POST /games/historylow/v1 */
@Serializable
data class ItadHistoryLowDto(
    val id: String,
    val low: ItadHistoryLowItemDto? = null,
)

@Serializable
data class ItadHistoryLowItemDto(
    val shop: ItadShopRefDto = ItadShopRefDto(),
    val price: ItadAmountDto = ItadAmountDto(),
    val regular: ItadAmountDto = ItadAmountDto(),
    val cut: Int = 0,
    val timestamp: String? = null,
)
