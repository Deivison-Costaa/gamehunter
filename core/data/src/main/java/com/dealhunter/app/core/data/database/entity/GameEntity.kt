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
    val description: String = "",
    val genres: String = "[]",         // JSON List<String>
    val tags: String = "[]",            // JSON List<String>
    val criticScore: Int? = null,
    val criticTier: String = "UNKNOWN",
    val rawgId: Int? = null,
    val igdbId: Int? = null,
    val steamAppId: Int? = null,
    val screenshotUrls: String = "[]",  // JSON List<String>
    val trailerUrls: String = "[]",     // JSON List<String>
    val cachedAt: Long = System.currentTimeMillis(),
)
