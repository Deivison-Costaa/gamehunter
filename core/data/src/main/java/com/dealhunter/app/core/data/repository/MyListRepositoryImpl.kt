package com.dealhunter.app.core.data.repository

import com.dealhunter.app.core.data.database.dao.AllTimeLowUpdate
import com.dealhunter.app.core.data.database.dao.KeyshopUpdate
import com.dealhunter.app.core.data.database.dao.PriceUpdate
import com.dealhunter.app.core.data.database.dao.SavedGameDao
import com.dealhunter.app.core.data.database.entity.SavedGameEntity
import com.dealhunter.app.core.domain.model.AllTimeLow
import com.dealhunter.app.core.domain.model.CriticTier
import com.dealhunter.app.core.domain.model.Price
import com.dealhunter.app.core.domain.model.SavedGame
import com.dealhunter.app.core.domain.repository.MyListRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

private val json = Json { ignoreUnknownKeys = true }

@Singleton
class MyListRepositoryImpl
    @Inject
    constructor(
        private val savedGameDao: SavedGameDao,
        private val clock: Clock,
    ) : MyListRepository {
        override fun getSavedGames(): Flow<List<SavedGame>> = savedGameDao.getAll().map { entities -> entities.map { it.toDomain() } }

        override suspend fun getSavedGame(gameId: String): SavedGame? = savedGameDao.getByGameId(gameId)?.toDomain()

        override suspend fun isGameSaved(gameId: String): Boolean = savedGameDao.isGameSaved(gameId) > 0

        override suspend fun saveMetadata(
            gameId: String,
            game: SavedGame,
        ) {
            savedGameDao.insert(game.toEntity())
        }

        override suspend fun savePriceSnapshot(
            gameId: String,
            prices: List<Price>,
        ) {
            val pricesJson =
                json.encodeToString(
                    prices.map { price ->
                        mapOf(
                            "current" to price.current.toString(),
                            "regular" to price.regular.toString(),
                            "cut" to price.cut.toString(),
                            "storeName" to price.storeName,
                            "storeId" to price.storeId,
                            "url" to price.url,
                            "drm" to price.drm,
                            "currency" to price.currency,
                            "voucher" to (price.voucher ?: ""),
                            "flag" to (price.flag ?: ""),
                        )
                    },
                )
            savedGameDao.updatePrices(gameId, pricesJson, System.currentTimeMillis())
        }

        override suspend fun saveAllTimeLow(
            gameId: String,
            atl: AllTimeLow?,
        ) {
            savedGameDao.updateAllTimeLow(gameId, serializeAllTimeLow(atl))
        }

        override suspend fun savePriceSnapshots(snapshots: Map<String, List<Price>>) {
            if (snapshots.isEmpty()) return
            val now = clock.millis()
            savedGameDao.updatePricesBatch(snapshots.map { (id, prices) -> PriceUpdate(id, serializePrices(prices), now) })
        }

        override suspend fun saveAllTimeLows(lows: Map<String, AllTimeLow?>) {
            if (lows.isEmpty()) return
            savedGameDao.updateAllTimeLowBatch(lows.map { (id, atl) -> AllTimeLowUpdate(id, serializeAllTimeLow(atl)) })
        }

        override suspend fun updateKeyshopPrices(updates: Map<String, Pair<Double, String>?>) {
            if (updates.isEmpty()) return
            val now = clock.millis()
            savedGameDao.updateKeyshopBatch(updates.map { (id, p) -> KeyshopUpdate(id, p?.first, p?.second, now) })
        }

        override suspend fun saveCoverPath(
            gameId: String,
            path: String?,
        ) {
            savedGameDao.updateCoverPath(gameId, path)
        }

        override suspend fun markAsSaved(
            gameId: String,
            savedAt: Instant,
        ) {
            val existing = savedGameDao.getByGameId(gameId) ?: return
            savedGameDao.update(existing.copy(savedAt = savedAt.toEpochMilli()))
        }

        override suspend fun updateNote(
            gameId: String,
            note: String,
        ) {
            savedGameDao.updateNote(gameId, note)
        }

        override suspend fun updateKeyshopPrice(
            gameId: String,
            price: Double?,
            currency: String?,
        ) {
            savedGameDao.updateKeyshopPrice(gameId, price, currency, clock.millis())
        }

        override suspend fun updateIgnoreKeyshop(
            gameId: String,
            ignore: Boolean,
        ) {
            savedGameDao.updateIgnoreKeyshop(gameId, ignore)
        }

        override suspend fun deleteGame(gameId: String) {
            savedGameDao.deleteGameAndAlert(gameId)
        }

        override suspend fun clearAll() {
            savedGameDao.deleteAllGamesAndAlerts()
        }

        private fun SavedGameEntity.toDomain(): SavedGame = SavedGame(
            id = id,
            gameId = gameId,
            title = title,
            developer = developer,
            description = description,
            coverUrl = coverUrl,
            localCoverPath = localCoverPath,
            prices = parsePrices(prices),
            allTimeLow = parseAllTimeLow(allTimeLow),
            criticScore = criticScore,
            criticTier = runCatching { CriticTier.valueOf(criticTier) }.getOrDefault(CriticTier.UNKNOWN),
            personalNote = personalNote,
            savedAt = Instant.ofEpochMilli(savedAt),
            pricesUpdatedAt = pricesUpdatedAt?.let { Instant.ofEpochMilli(it) },
            hasFreshPrices = hasFreshPrices,
            tags = runCatching { json.decodeFromString<List<String>>(tags) }.getOrDefault(emptyList()),
            keyshopPrice = keyshopPrice,
            keyshopCurrency = keyshopCurrency,
            ignoreKeyshopFromBestPrice = ignoreKeyshopFromBestPrice,
        )

        private fun parsePrices(pricesJson: String): List<Price> = runCatching {
            json.decodeFromString<List<Map<String, String>>>(pricesJson).map { map ->
                Price(
                    current = map["current"]?.toDoubleOrNull() ?: 0.0,
                    regular = map["regular"]?.toDoubleOrNull() ?: 0.0,
                    cut = map["cut"]?.toIntOrNull() ?: 0,
                    storeName = map["storeName"] ?: "",
                    storeId = map["storeId"] ?: "",
                    url = map["url"] ?: "",
                    drm = map["drm"] ?: "",
                    currency = map["currency"] ?: "BRL",
                    voucher = map["voucher"]?.takeIf { it.isNotBlank() },
                    flag = map["flag"]?.takeIf { it.isNotBlank() },
                )
            }
        }.getOrDefault(emptyList())

        private fun serializePrices(prices: List<Price>): String = json.encodeToString(
            prices.map { price ->
                mapOf(
                    "current" to price.current.toString(),
                    "regular" to price.regular.toString(),
                    "cut" to price.cut.toString(),
                    "storeName" to price.storeName,
                    "storeId" to price.storeId,
                    "url" to price.url,
                    "drm" to price.drm,
                    "currency" to price.currency,
                    "voucher" to (price.voucher ?: ""),
                    "flag" to (price.flag ?: ""),
                )
            },
        )

        private fun serializeAllTimeLow(atl: AllTimeLow?): String? {
            if (atl == null) return null
            return json.encodeToString(
                mapOf(
                    "price" to atl.price.toString(),
                    "date" to atl.date.toString(),
                    "storeName" to atl.storeName,
                    "cut" to atl.cut.toString(),
                ),
            )
        }

        private fun parseAllTimeLow(atlJson: String?): AllTimeLow? {
            if (atlJson == null) return null
            return runCatching {
                val map = json.decodeFromString<Map<String, String>>(atlJson)
                AllTimeLow(
                    price = map["price"]?.toDoubleOrNull() ?: return@runCatching null,
                    date = map["date"]?.toLongOrNull() ?: 0L,
                    storeName = map["storeName"] ?: "",
                    cut = map["cut"]?.toIntOrNull() ?: 0,
                )
            }.getOrNull()
        }

        private fun SavedGame.toEntity(): SavedGameEntity = SavedGameEntity(
            id = id,
            gameId = gameId,
            title = title,
            developer = developer,
            description = description,
            coverUrl = coverUrl,
            localCoverPath = localCoverPath,
            prices = serializePrices(prices),
            allTimeLow = serializeAllTimeLow(allTimeLow),
            criticScore = criticScore,
            criticTier = criticTier.name,
            personalNote = personalNote,
            savedAt = savedAt.toEpochMilli(),
            pricesUpdatedAt = pricesUpdatedAt?.toEpochMilli(),
            hasFreshPrices = hasFreshPrices,
            tags = json.encodeToString(tags),
            keyshopPrice = keyshopPrice,
            keyshopCurrency = keyshopCurrency,
            keyshopUpdatedAt = if (keyshopPrice != null) clock.millis() else 0L,
            ignoreKeyshopFromBestPrice = ignoreKeyshopFromBestPrice,
        )
    }
