package com.dealhunter.app.core.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.dealhunter.app.core.data.database.entity.AlertLogEntity

@Dao
interface AlertLogDao {
    @Insert
    suspend fun insert(log: AlertLogEntity)

    /** Grava todos os registros numa única transação e devolve os ids gerados. */
    @Insert
    suspend fun insertAll(logs: List<AlertLogEntity>): List<Long>

    @Query("DELETE FROM alert_log WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("SELECT * FROM alert_log WHERE sentAt > :afterMillis ORDER BY sentAt DESC")
    suspend fun getRecent(afterMillis: Long): List<AlertLogEntity>

    @Query("SELECT COUNT(*) FROM alert_log WHERE gameId = :gameId")
    suspend fun countByGame(gameId: String): Int

    @Query("DELETE FROM alert_log WHERE sentAt < :beforeMillis")
    suspend fun deleteOlderThan(beforeMillis: Long)

    @Query("DELETE FROM alert_log")
    suspend fun deleteAll()
}
