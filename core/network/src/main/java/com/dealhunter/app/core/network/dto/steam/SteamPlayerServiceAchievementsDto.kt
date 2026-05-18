package com.dealhunter.app.core.network.dto.steam

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// IPlayerService/GetGameAchievements/v1/ — sem API key, retorna descrições ocultas + % + ícones
@Serializable
data class SteamPlayerServiceAchievementsResponseDto(
    val response: SteamPlayerServiceAchievementsDto = SteamPlayerServiceAchievementsDto(),
)

@Serializable
data class SteamPlayerServiceAchievementsDto(
    val achievements: List<SteamPlayerServiceAchievementDto> = emptyList(),
)

@Serializable
data class SteamPlayerServiceAchievementDto(
    @SerialName("internal_name") val internalName: String = "",
    @SerialName("localized_name") val localizedName: String = "",
    @SerialName("localized_desc") val localizedDesc: String = "",
    val icon: String = "",
    @SerialName("icon_gray") val iconGray: String = "",
    val hidden: Boolean = false,
    @SerialName("player_percent_unlocked") val playerPercentUnlocked: String = "0",
)
