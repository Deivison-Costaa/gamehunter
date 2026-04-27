package com.dealhunter.app.core.domain.repository

import com.dealhunter.app.core.domain.model.WishlistItem
import kotlinx.coroutines.flow.Flow

interface WishlistRepository {
    fun getWishlist(): Flow<List<WishlistItem>>

    suspend fun addItem(item: WishlistItem)

    suspend fun removeItem(gameId: String)

    suspend fun getAllActiveAlerts(): List<WishlistItem>
}
