package com.dealhunter.app.core.network.dto.steamplayers

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CurrentPlayersResponseDto(
    val response: CurrentPlayersDto = CurrentPlayersDto(),
)

@Serializable
data class CurrentPlayersDto(
    @SerialName("player_count") val playerCount: Int = 0,
    val result: Int = 0,
)
