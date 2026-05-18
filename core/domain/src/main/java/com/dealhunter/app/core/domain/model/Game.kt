package com.dealhunter.app.core.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class Game(
    val id: String,
    val title: String,
    val coverUrl: String?,
    val developer: String = "",
    val publisher: String = "",
    val releaseDate: Long? = null,
    val genres: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val shortDescription: String = "",
    val description: String = "",
    val minimumRequirements: String = "",
    val recommendedRequirements: String = "",
    val criticScore: Int? = null,
    val criticTier: CriticTier = CriticTier.UNKNOWN,
    val steamScore: Int? = null, // 0-100 % positive reviews
    val steamText: String? = null, // "Very Positive", etc.
    val steamReviewCount: Int? = null, // total review count
    val steamCategories: List<SteamCategory> = emptyList(),
    val achievementsHighlight: AchievementsHighlight? = null,
    val screenshotUrls: List<String> = emptyList(),
    val trailers: List<GameTrailer> = emptyList(),
    val prices: List<Price> = emptyList(),
    val allTimeLow: AllTimeLow? = null,
    val isAllTimeLow: Boolean = false,
    val isFree: Boolean = false,
    val isHotDeal: Boolean = false,
    val gameUrl: String = "", // external URL (F2P profile, store page, etc.)
    val steamAppId: Int? = null,
    val igdbId: Int? = null,
)

enum class CriticTier { MIGHTY, STRONG, FAIR, WEAK, UNKNOWN }
