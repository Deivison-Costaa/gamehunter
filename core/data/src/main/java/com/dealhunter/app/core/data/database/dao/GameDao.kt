package com.dealhunter.app.core.data.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.dealhunter.app.core.data.database.entity.GameEntity

@Dao
interface GameDao {
    @Upsert
    suspend fun upsert(game: GameEntity)

    @Upsert
    suspend fun upsertAll(games: List<GameEntity>)

    @Query("SELECT * FROM games WHERE id = :id")
    suspend fun getById(id: String): GameEntity?

    @Query("SELECT * FROM games WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<String>): List<GameEntity>

    @Query("SELECT * FROM games WHERE title LIKE '%' || :query || '%'")
    suspend fun searchByTitle(query: String): List<GameEntity>

    @Query("SELECT * FROM games ORDER BY cachedAt DESC")
    suspend fun getAll(): List<GameEntity>

    @Query("DELETE FROM games WHERE cachedAt < :beforeMillis")
    suspend fun deleteCachedBefore(beforeMillis: Long)

    @Query("DELETE FROM games")
    suspend fun deleteAll()

    @Query("SELECT * FROM games WHERE steamAppId = :steamAppId LIMIT 1")
    suspend fun getBySteamAppId(steamAppId: Int): GameEntity?

    @Query("UPDATE games SET steamAppId = :steamAppId WHERE id = :gameId AND steamAppId IS NULL")
    suspend fun updateSteamAppIdIfMissing(
        gameId: String,
        steamAppId: Int,
    )
}
