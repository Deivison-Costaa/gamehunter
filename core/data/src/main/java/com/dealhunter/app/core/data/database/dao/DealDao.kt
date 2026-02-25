package com.dealhunter.app.core.data.database.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.dealhunter.app.core.data.database.entity.DealEntity

@Dao
interface DealDao {

    @Upsert
    suspend fun upsertAll(deals: List<DealEntity>)

    @Query("SELECT * FROM deals ORDER BY savings DESC")
    fun getAllPaged(): PagingSource<Int, DealEntity>

    @Query("SELECT * FROM deals ORDER BY savings DESC LIMIT :limit")
    suspend fun getTopDeals(limit: Int = 10): List<DealEntity>

    @Query("SELECT * FROM deals WHERE isATL = 1 ORDER BY salePrice ASC LIMIT :limit")
    suspend fun getAllTimeLowDeals(limit: Int = 10): List<DealEntity>

    @Query("SELECT * FROM deals WHERE isFree = 1 ORDER BY cachedAt DESC")
    suspend fun getFreeDeals(): List<DealEntity>

    @Query("DELETE FROM deals WHERE cachedAt < :beforeMillis")
    suspend fun deleteOlderThan(beforeMillis: Long)

    @Query("DELETE FROM deals")
    suspend fun deleteAll()
}
