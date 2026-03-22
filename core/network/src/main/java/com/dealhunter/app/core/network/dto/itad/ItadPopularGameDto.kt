package com.dealhunter.app.core.network.dto.itad

import kotlinx.serialization.Serializable

/** Item from GET /stats/most-popular/v1 */
@Serializable
data class ItadPopularGameDto(
    val position: Int = 0,
    val id: String,
    val slug: String = "",
    val title: String = "",
    val type: String = "game",
    val mature: Boolean = false,
    val count: Int = 0,
)
