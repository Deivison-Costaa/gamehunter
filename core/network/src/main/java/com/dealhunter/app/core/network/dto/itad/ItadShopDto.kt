package com.dealhunter.app.core.network.dto.itad

import kotlinx.serialization.Serializable

/** Item in the response from GET /shops/v1 */
@Serializable
data class ItadShopDto(
    val id: String,
    val title: String = "",
    val color: String? = null,
    val deals: Int = 0,
)
