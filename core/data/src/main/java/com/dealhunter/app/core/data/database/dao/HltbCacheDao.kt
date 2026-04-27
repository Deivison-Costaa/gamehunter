package com.dealhunter.app.core.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.dealhunter.app.core.data.database.entity.HltbCacheEntity

@Dao
interface HltbCacheDao {
    @Query("SELECT * FROM hltb_cache WHERE queryNorm = :queryNorm")
    suspend fun getByQuery(queryNorm: String): HltbCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: HltbCacheEntity)

    @Query("DELETE FROM hltb_cache WHERE fetchedAt < :olderThan")
    suspend fun deleteOlderThan(olderThan: Long)
}
