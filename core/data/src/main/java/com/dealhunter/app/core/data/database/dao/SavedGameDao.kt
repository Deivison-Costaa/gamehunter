package com.dealhunter.app.core.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.dealhunter.app.core.data.database.entity.SavedGameEntity
import kotlinx.coroutines.flow.Flow

data class PriceUpdate(
    val gameId: String,
    val pricesJson: String,
    val updatedAt: Long,
)

data class KeyshopUpdate(
    val gameId: String,
    val price: Double?,
    val currency: String?,
    val updatedAt: Long,
)

data class AllTimeLowUpdate(
    val gameId: String,
    val atlJson: String?,
)

@Dao
interface SavedGameDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(game: SavedGameEntity)

    @Update
    suspend fun update(game: SavedGameEntity)

    @Query("DELETE FROM saved_games WHERE gameId = :gameId")
    suspend fun deleteByGameId(gameId: String)

    @Query(DELETE_ALERT_BY_GAME_ID_SQL)
    suspend fun deleteAlertByGameId(gameId: String)

    @Query("DELETE FROM price_alerts")
    suspend fun deleteAllAlerts()

    /** Remove o jogo e o alerta dele juntos, para não sobrar alerta de um jogo que saiu da lista. */
    @Transaction
    suspend fun deleteGameAndAlert(gameId: String) {
        deleteByGameId(gameId)
        deleteAlertByGameId(gameId)
    }

    @Transaction
    suspend fun deleteAllGamesAndAlerts() {
        deleteAll()
        deleteAllAlerts()
    }

    @Query("DELETE FROM saved_games")
    suspend fun deleteAll()

    @Query("SELECT * FROM saved_games ORDER BY savedAt DESC")
    fun getAll(): Flow<List<SavedGameEntity>>

    @Query("SELECT * FROM saved_games ORDER BY savedAt DESC")
    suspend fun getAllOnce(): List<SavedGameEntity>

    @Query("SELECT * FROM saved_games WHERE gameId = :gameId LIMIT 1")
    suspend fun getByGameId(gameId: String): SavedGameEntity?

    @Query("SELECT COUNT(*) FROM saved_games WHERE gameId = :gameId")
    suspend fun isGameSaved(gameId: String): Int

    @Query("UPDATE saved_games SET personalNote = :note WHERE gameId = :gameId")
    suspend fun updateNote(
        gameId: String,
        note: String,
    )

    @Query("UPDATE saved_games SET prices = :pricesJson, pricesUpdatedAt = :updatedAt, hasFreshPrices = 1 WHERE gameId = :gameId")
    suspend fun updatePrices(
        gameId: String,
        pricesJson: String,
        updatedAt: Long,
    )

    /**
     * Aplica múltiplas atualizações em uma única transação — evita N transactions
     * separadas e N notificações ao Flow getAll() (que dispararia recomposição em
     * cascata em qualquer Composable observando a lista).
     */
    @Transaction
    suspend fun updatePricesBatch(updates: List<PriceUpdate>) {
        updates.forEach { (gameId, json, ts) -> updatePrices(gameId, json, ts) }
    }

    @Query("UPDATE saved_games SET allTimeLow = :atlJson WHERE gameId = :gameId")
    suspend fun updateAllTimeLow(
        gameId: String,
        atlJson: String?,
    )

    /**
     * Versão batch — uma única transação para N updates, evitando N notificações ao Flow
     * `getAll()` durante a fase 3 do `PriceAlertWorker` (que atualiza ATL de todos os jogos
     * salvos em sequência). Mesmo padrão de `updatePricesBatch`.
     */
    @Transaction
    suspend fun updateAllTimeLowBatch(updates: List<AllTimeLowUpdate>) {
        updates.forEach { (gameId, json) -> updateAllTimeLow(gameId, json) }
    }

    @Query("UPDATE saved_games SET localCoverPath = :path WHERE gameId = :gameId")
    suspend fun updateCoverPath(
        gameId: String,
        path: String?,
    )

    @Query(
        "UPDATE saved_games SET keyshopPrice = :price, keyshopCurrency = :currency, keyshopUpdatedAt = :updatedAt " +
            "WHERE gameId = :gameId",
    )
    suspend fun updateKeyshopPrice(
        gameId: String,
        price: Double?,
        currency: String?,
        updatedAt: Long,
    )

    /** Uma transação para N jogos: a lista da Minha Lista recompõe uma vez só, não N vezes. */
    @Transaction
    suspend fun updateKeyshopBatch(updates: List<KeyshopUpdate>) {
        updates.forEach { updateKeyshopPrice(it.gameId, it.price, it.currency, it.updatedAt) }
    }

    @Query("UPDATE saved_games SET ignoreKeyshopFromBestPrice = :ignore WHERE gameId = :gameId")
    suspend fun updateIgnoreKeyshop(
        gameId: String,
        ignore: Boolean,
    )

    companion object {
        const val DELETE_ALERT_BY_GAME_ID_SQL = "DELETE FROM price_alerts WHERE gameId = :gameId"
    }
}
