package com.dealhunter.app.core.network.dto.itad

import kotlinx.serialization.Serializable

/** Wrapper response from POST /games/overview/v2 — { "prices": [...], "bundles": [...] } */
@Serializable
data class ItadOverviewResponseDto(
    val prices: List<ItadOverviewDto> = emptyList(),
)

/** Item in the "prices" array of POST /games/overview/v2 */
@Serializable
data class ItadOverviewDto(
    val id: String,
    val current: ItadOverviewPriceDto? = null,
    val lowest: ItadOverviewPriceDto? = null,
)

@Serializable
data class ItadOverviewPriceDto(
    val shop: ItadShopRefDto? = null,
    val price: ItadAmountDto? = null,
    val regular: ItadAmountDto? = null,
    val cut: Int = 0,
    val flag: String? = null,
    val url: String? = null,
    val timestamp: String? = null,
)
