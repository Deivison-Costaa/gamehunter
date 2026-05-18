package com.dealhunter.app.core.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "games")
data class GameEntity(
    @PrimaryKey val id: String,
    val title: String,
    val coverUrl: String?,
    val developer: String = "",
    val publisher: String = "",
    val shortDescription: String = "",
    val description: String = "",
    val minimumRequirements: String = "",
    val recommendedRequirements: String = "",
    val genres: String = "[]", // JSON List<String>
    val tags: String = "[]", // JSON List<String>
    val criticScore: Int? = null,
    val criticTier: String = "UNKNOWN",
    val steamScore: Int? = null,
    val steamText: String? = null,
    val steamReviewCount: Int? = null,
    val rawgId: Int? = null,
    val igdbId: Int? = null,
    val steamAppId: Int? = null,
    val screenshotUrls: String = "[]", // JSON List<String>
    val trailerUrls: String = "[]",    // obsoleto — mantido para compatibilidade de schema
    val releaseDate: Long? = null,     // epoch millis (UTC start of day quando origem é date-only)
    val trailers: String = "[]",       // JSON List<GameTrailer> (name, thumbnailUrl, mp4Url)
    val steamCategories: String = "[]",      // JSON List<SteamCategoryJson>
    val achievementsTotal: Int = 0,
    val achievementsHighlighted: String = "[]", // JSON List<AchievementHighlightedJson>
    val cachedAt: Long = System.currentTimeMillis(),
)
