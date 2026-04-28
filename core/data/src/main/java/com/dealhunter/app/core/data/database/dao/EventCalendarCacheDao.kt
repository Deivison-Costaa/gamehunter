package com.dealhunter.app.core.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.dealhunter.app.core.data.database.entity.EventCalendarCacheEntity

@Dao
interface EventCalendarCacheDao {
    @Query("SELECT * FROM event_calendar_cache WHERE cacheKey = :cacheKey")
    suspend fun get(cacheKey: String): EventCalendarCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: EventCalendarCacheEntity)
}
