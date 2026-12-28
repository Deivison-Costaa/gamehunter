package com.dealhunter.app.core.network.dto.steam

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SteamGetSchemaForGameResponseDto(
    val game: SteamSchemaGameDto = SteamSchemaGameDto(),
)

@Serializable
data class SteamSchemaGameDto(
    val gameName: String = "",
    val availableGameStats: SteamAvailableGameStatsDto? = null,
)

@Serializable
data class SteamAvailableGameStatsDto(
    val achievements: List<SteamSchemaAchievementDto> = emptyList(),
)

@Serializable
data class SteamSchemaAchievementDto(
    val name: String = "",
    val displayName: String = "",
    val description: String = "",
    val icon: String = "",
    val icongray: String = "",
    val hidden: Int = 0,
)

// GetGlobalAchievementPercentagesForApp — não requer API key
// Estrutura real: { achievementpercentages: { achievements: { achievement: [...] } } }
// "percent" chega como String ("75.2"), não Float.
@Serializable
data class SteamGlobalAchievementPercentsResponseDto(
    @SerialName("achievementpercentages") val achievementPercentages: SteamAchievementPercentagesWrapper = SteamAchievementPercentagesWrapper(),
)

@Serializable
data class SteamAchievementPercentagesWrapper(
    val achievements: SteamAchievementsContainer = SteamAchievementsContainer(),
)

@Serializable
data class SteamAchievementsContainer(
    val achievement: List<SteamAchievementPercentDto> = emptyList(),
)

@Serializable
data class SteamAchievementPercentDto(
    val name: String = "",
    val percent: String = "0",
)
