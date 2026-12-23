package com.dealhunter.app.core.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_games")
data class SavedGameEntity(
    @PrimaryKey val id: String,
    val gameId: String,
    val title: String,
    val developer: String = "",
    val description: String = "",
    val coverUrl: String?,
    val localCoverPath: String? = null,
    val prices: String = "[]", // JSON List<Price>
    val allTimeLow: String? = null, // JSON AllTimeLow?
    val criticScore: Int? = null,
    val criticTier: String = "UNKNOWN",
    val personalNote: String = "",
    val savedAt: Long,
    val pricesUpdatedAt: Long? = null,
    val hasFreshPrices: Boolean = false,
    val tags: String = "[]", // JSON List<String>
    val keyshopPrice: Double? = null,
    val keyshopCurrency: String? = null,
    val keyshopUpdatedAt: Long = 0L, // epoch millis da última consulta ao GG.deals; 0 = nunca
    val ignoreKeyshopFromBestPrice: Boolean = false,
)
