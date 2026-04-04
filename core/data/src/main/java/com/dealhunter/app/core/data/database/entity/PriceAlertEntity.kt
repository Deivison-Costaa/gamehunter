package com.dealhunter.app.core.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "price_alerts")
data class PriceAlertEntity(
    @PrimaryKey val gameId: String,
    val alertType: String,           // "PERCENTAGE" ou "MAX_PRICE"
    val threshold: Double,
    val storeIds: String = "[]",     // JSON List<Int>
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)
