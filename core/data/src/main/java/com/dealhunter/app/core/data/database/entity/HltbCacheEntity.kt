package com.dealhunter.app.core.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Local cache for HowLongToBeat lookups. Keyed by the normalized query (lowercase,
 * trimmed) so that "Hades", "hades " and "  HADES" share the same row. Hours are
 * stored as nullable Doubles — `null` means HLTB had no community data for that
 * category, vs `0.0` which would imply "0 hours" (semantically different).
 */
@Entity(tableName = "hltb_cache")
data class HltbCacheEntity(
    @PrimaryKey val queryNorm: String,
    val matchedName: String,
    val releaseYear: Int?,
    val mainHours: Double?,
    val mainPlusHours: Double?,
    val completionistHours: Double?,
    val confidence: Float,
    val fetchedAt: Long,
)
