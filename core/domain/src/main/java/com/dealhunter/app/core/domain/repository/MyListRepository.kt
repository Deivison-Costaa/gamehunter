package com.dealhunter.app.core.domain.repository

import com.dealhunter.app.core.domain.model.AllTimeLow
import com.dealhunter.app.core.domain.model.Price
import com.dealhunter.app.core.domain.model.SavedGame
import kotlinx.coroutines.flow.Flow
import java.time.Instant

interface MyListRepository {
    fun getSavedGames(): Flow<List<SavedGame>>

    suspend fun getSavedGame(gameId: String): SavedGame?

    suspend fun isGameSaved(gameId: String): Boolean

    suspend fun saveMetadata(
        gameId: String,
        game: SavedGame,
    )

    suspend fun savePriceSnapshot(
        gameId: String,
        prices: List<Price>,
    )

    suspend fun saveAllTimeLow(
        gameId: String,
        atl: AllTimeLow?,
    )

    /** Grava os preços de vários jogos numa só transação (uma única notificação à lista). */
    suspend fun savePriceSnapshots(snapshots: Map<String, List<Price>>)

    /** Grava o menor preço histórico de vários jogos numa só transação. */
    suspend fun saveAllTimeLows(lows: Map<String, AllTimeLow?>)

    /** Atualiza o preço keyshop de vários jogos numa só transação; `null` limpa o preço. */
    suspend fun updateKeyshopPrices(updates: Map<String, Pair<Double, String>?>)

    suspend fun saveCoverPath(
        gameId: String,
        path: String?,
    )

    suspend fun markAsSaved(
        gameId: String,
        savedAt: Instant,
    )

    suspend fun updateNote(
        gameId: String,
        note: String,
    )

    suspend fun updateKeyshopPrice(
        gameId: String,
        price: Double?,
        currency: String?,
    )

    suspend fun updateIgnoreKeyshop(
        gameId: String,
        ignore: Boolean,
    )

    suspend fun deleteGame(gameId: String)

    suspend fun clearAll()
}
