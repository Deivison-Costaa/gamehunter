package com.dealhunter.app.core.network.dto.itad

import kotlinx.serialization.Serializable

/** Item in the list returned by GET /deals/v2 */
@Serializable
data class ItadDealDto(
    val id: String = "",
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
    val count: Int = 0,
    val offset: Int = 0,
    val limit: Int = 20,
) {
    val hasMore: Boolean get() = offset + list.size < count
}
