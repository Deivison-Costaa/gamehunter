package com.dealhunter.app.core.data.repository

import com.dealhunter.app.core.data.database.dao.WishlistDao
import com.dealhunter.app.core.data.database.entity.WishlistEntity
import com.dealhunter.app.core.domain.model.AlertChannel
import com.dealhunter.app.core.domain.model.WishlistItem
import com.dealhunter.app.core.domain.repository.WishlistRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

private val json = Json { ignoreUnknownKeys = true }

@Singleton
class WishlistRepositoryImpl
    @Inject
    constructor(
        private val wishlistDao: WishlistDao,
    ) : WishlistRepository {
        override fun getWishlist(): Flow<List<WishlistItem>> = wishlistDao.getAll().map { entities -> entities.map { it.toDomain() } }

        override suspend fun addItem(item: WishlistItem) {
            wishlistDao.insert(item.toEntity())
        }

        override suspend fun removeItem(gameId: String) {
            wishlistDao.deleteByGameId(gameId)
        }

        override suspend fun getAllActiveAlerts(): List<WishlistItem> = wishlistDao.getActiveAlerts().map { it.toDomain() }

        private fun WishlistEntity.toDomain(): WishlistItem = WishlistItem(
            id = id,
            gameId = gameId,
            title = title,
            coverUrl = coverUrl,
            currentPrice = currentPrice,
            targetPrice = targetPrice,
            regularPrice = regularPrice,
            alertChannels =
                runCatching {
                    json
                        .decodeFromString<List<String>>(alertChannels)
                        .mapNotNull { runCatching { AlertChannel.valueOf(it) }.getOrNull() }
                        .toSet()
                }.getOrDefault(setOf(AlertChannel.PUSH)),
            addedAt = Instant.ofEpochMilli(addedAt),
            lastAlertAt = lastAlertAt?.let { Instant.ofEpochMilli(it) },
            isAlertActive = isActive,
        )

        private fun WishlistItem.toEntity(): WishlistEntity = WishlistEntity(
            id = id,
            gameId = gameId,
            title = title,
            coverUrl = coverUrl,
            targetPrice = targetPrice,
            currentPrice = currentPrice,
            regularPrice = regularPrice,
            alertChannels = json.encodeToString(alertChannels.map { it.name }),
            addedAt = addedAt.toEpochMilli(),
            lastAlertAt = lastAlertAt?.toEpochMilli(),
            isActive = isAlertActive,
        )
    }
