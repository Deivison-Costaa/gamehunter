package com.dealhunter.app.core.network.dto.steam

import kotlinx.serialization.Serializable

@Serializable
data class SteamGetPlayerSummariesResponseDto(
    val response: SteamPlayersDto,
)

@Serializable
data class SteamPlayersDto(
    val players: List<SteamPlayerDto> = emptyList(),
)

@Serializable
data class SteamPlayerDto(
    val steamid: String = "",
    val personaname: String = "",
    val avatarfull: String? = null,
    val profileurl: String? = null,
    val personastate: Int = 0,
)
