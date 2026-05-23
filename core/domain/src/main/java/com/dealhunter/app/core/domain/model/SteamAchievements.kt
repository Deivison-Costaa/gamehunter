package com.dealhunter.app.core.domain.model

import androidx.compose.runtime.Immutable

/** Sumário persistido: total + até 9 destaques vindos do api/appdetails. */
@Immutable
data class AchievementsHighlight(
    val total: Int,
    val highlighted: List<HighlightedAchievement>,
)

@Immutable
data class HighlightedAchievement(
    val name: String,
    val iconUrl: String,
)

/** Lista completa de conquistas, efêmera (GetSchemaForGame). */
@Immutable
data class SteamAchievements(
    val items: List<SteamAchievement>,
)

@Immutable
data class SteamAchievement(
    val apiName: String,
    val displayName: String,
    val description: String,
    val iconUrl: String,
    val iconGrayUrl: String,
    val hidden: Boolean,
    val globalPercent: Float? = null,
)
