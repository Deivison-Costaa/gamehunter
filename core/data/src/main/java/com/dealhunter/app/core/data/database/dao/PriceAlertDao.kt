package com.dealhunter.app.core.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.dealhunter.app.core.data.database.entity.PriceAlertEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PriceAlertDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(alert: PriceAlertEntity)

    @Query("SELECT * FROM price_alerts WHERE gameId = :gameId LIMIT 1")
    fun getByGameId(gameId: String): Flow<PriceAlertEntity?>

    @Query("SELECT * FROM price_alerts")
    fun getAll(): Flow<List<PriceAlertEntity>>

    @Query("SELECT * FROM price_alerts")
    suspend fun getAllOnce(): List<PriceAlertEntity>

    @Query("DELETE FROM price_alerts WHERE gameId = :gameId")
    suspend fun deleteByGameId(gameId: String)
}
