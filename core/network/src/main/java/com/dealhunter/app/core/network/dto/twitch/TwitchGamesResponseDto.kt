package com.dealhunter.app.core.network.dto.twitch

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Resposta de `GET /helix/games?name=X`. `id` é o Twitch game id usado em `/streams`. */
@Serializable
data class TwitchGamesResponseDto(
    @SerialName("data") val games: List<TwitchGameDto> = emptyList(),
)

@Serializable
data class TwitchGameDto(
    @SerialName("id") val id: String = "",
    @SerialName("name") val name: String = "",
)
