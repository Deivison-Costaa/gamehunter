package com.dealhunter.app.core.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "wishlist")
data class WishlistEntity(
    @PrimaryKey val id: String,
    val gameId: String,
    val title: String,
    val coverUrl: String?,
    val targetPrice: Double,
    val currentPrice: Double?,
    val regularPrice: Double?,
    val alertChannels: String = "[\"PUSH\"]",  // JSON Set<AlertChannel>
    val addedAt: Long,
    val lastAlertAt: Long? = null,
    val isActive: Boolean = true,
)
