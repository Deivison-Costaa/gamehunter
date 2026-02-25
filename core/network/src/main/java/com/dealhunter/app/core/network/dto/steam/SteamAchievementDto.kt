package com.dealhunter.app.core.network.dto.steam

import kotlinx.serialization.Serializable

@Serializable
data class SteamGetPlayerAchievementsResponseDto(
    val playerstats: SteamPlayerStatsDto,
)

@Serializable
data class SteamPlayerStatsDto(
    val steamID: String? = null,
    val gameName: String? = null,
    val achievements: List<SteamAchievementDto> = emptyList(),
    val success: Boolean = true,
)

@Serializable
data class SteamAchievementDto(
    val apiname: String = "",
    val achieved: Int = 0,
    val unlocktime: Long = 0L,
    val name: String? = null,
    val description: String? = null,
)
