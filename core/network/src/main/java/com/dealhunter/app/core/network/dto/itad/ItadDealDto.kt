package com.dealhunter.app.core.network.dto.itad

import kotlinx.serialization.Serializable

/** Item in the list returned by GET /deals/v2 */
@Serializable
data class ItadDealDto(
    val id: String,
    val slug: String = "",
    val title: String = "",
    val type: String = "game",
    val deal: ItadDealItemDto = ItadDealItemDto(),
    val assets: ItadAssetsDto? = null,
)

/** Full response wrapper from GET /deals/v2 */
@Serializable
data class ItadDealsResponseDto(
    val list: List<ItadDealDto> = emptyList(),
    val pages: Int = 0,
    val hasMore: Boolean = false,
)
