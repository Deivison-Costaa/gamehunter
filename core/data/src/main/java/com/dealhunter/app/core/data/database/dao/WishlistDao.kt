package com.dealhunter.app.core.data.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.dealhunter.app.core.data.database.entity.WishlistEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WishlistDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: WishlistEntity)

    @Update
    suspend fun update(item: WishlistEntity)

    @Query("DELETE FROM wishlist WHERE gameId = :gameId")
    suspend fun deleteByGameId(gameId: String)

    @Query("SELECT * FROM wishlist ORDER BY addedAt DESC")
    fun getAll(): Flow<List<WishlistEntity>>

    @Query("SELECT * FROM wishlist WHERE gameId = :gameId LIMIT 1")
    suspend fun getByGameId(gameId: String): WishlistEntity?

    @Query("SELECT * FROM wishlist WHERE isActive = 1")
    suspend fun getActiveAlerts(): List<WishlistEntity>

    @Query("SELECT COUNT(*) FROM wishlist WHERE gameId = :gameId")
    suspend fun isInWishlist(gameId: String): Int
}
