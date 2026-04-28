package com.dealhunter.app.core.network.dto.twitch

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Resposta de `GET /helix/streams?game_id=X`. `data` lista até `first` streams ao vivo. */
@Serializable
data class TwitchStreamsResponseDto(
    @SerialName("data") val streams: List<TwitchStreamDto> = emptyList(),
    @SerialName("pagination") val pagination: TwitchPaginationDto? = null,
)

@Serializable
data class TwitchStreamDto(
    @SerialName("id") val id: String = "",
    @SerialName("user_name") val userName: String = "",
    @SerialName("viewer_count") val viewerCount: Int = 0,
    @SerialName("game_name") val gameName: String = "",
)

@Serializable
data class TwitchPaginationDto(
    @SerialName("cursor") val cursor: String? = null,
)
