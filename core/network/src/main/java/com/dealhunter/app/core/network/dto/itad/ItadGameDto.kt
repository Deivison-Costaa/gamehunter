package com.dealhunter.app.core.network.dto.itad

import kotlinx.serialization.Serializable

@Serializable
data class ItadGameDto(
    val id: String,
    val slug: String = "",
    val title: String = "",
    val type: String = "game",
    val mature: Boolean = false,
    val assets: ItadGameAssetsDto? = null,
)
