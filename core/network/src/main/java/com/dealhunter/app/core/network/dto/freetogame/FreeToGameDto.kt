package com.dealhunter.app.core.network.dto.freetogame

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FreeToGameDto(
    val id: Int,
    val title: String = "",
    val thumbnail: String? = null,
    @SerialName("short_description") val shortDescription: String? = null,
    @SerialName("game_url") val gameUrl: String? = null,
    val genre: String? = null,
    val platform: String? = null,
    val publisher: String? = null,
    val developer: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("freetogame_profile_url") val profileUrl: String? = null,
)
