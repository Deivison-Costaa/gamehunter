package com.dealhunter.app.core.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.dealhunter.app.core.data.database.entity.PriceHistoryEntity

@Dao
interface PriceHistoryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: PriceHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<PriceHistoryEntity>)

    @Query("SELECT * FROM price_history WHERE gameId = :gameId ORDER BY recordedAt DESC")
    suspend fun getByGame(gameId: String): List<PriceHistoryEntity>

    @Query("DELETE FROM price_history WHERE recordedAt < :beforeMillis")
    suspend fun deleteOlderThan(beforeMillis: Long)
}
