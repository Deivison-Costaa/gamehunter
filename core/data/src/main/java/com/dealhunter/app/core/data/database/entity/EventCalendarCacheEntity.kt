package com.dealhunter.app.core.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Single-row cache for the sale calendar JSON. The whole payload is stored as a string
 * so future schema additions in the JSON don't require a Room migration.
 */
@Entity(tableName = "event_calendar_cache")
data class EventCalendarCacheEntity(
    @PrimaryKey val cacheKey: String,
    val payload: String,
    val fetchedAt: Long,
)
