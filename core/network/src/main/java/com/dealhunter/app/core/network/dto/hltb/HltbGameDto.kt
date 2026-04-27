package com.dealhunter.app.core.network.dto.hltb

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class HltbGameDto(
    @SerialName("game_id") val gameId: Int,
    @SerialName("game_name") val gameName: String,
    @SerialName("game_image") val gameImage: String? = null,
    @SerialName("release_world") val releaseWorld: Int? = null,
    @SerialName("comp_main") val compMainSeconds: Long = 0,
    @SerialName("comp_plus") val compPlusSeconds: Long = 0,
    @SerialName("comp_100") val comp100Seconds: Long = 0,
    @SerialName("comp_all") val compAllSeconds: Long = 0,
)
