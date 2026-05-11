package com.dealhunter.app.core.data.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "deals",
    foreignKeys = [
        ForeignKey(
            entity = GameEntity::class,
            parentColumns = ["id"],
            childColumns = ["gameId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["gameId"])],
)
data class DealEntity(
    @PrimaryKey val id: String,
    val gameId: String,
    val title: String,
    val coverUrl: String?,
    val salePrice: Double,
    val normalPrice: Double,
    val savings: Int,
    val storeName: String,
    val storeId: String,
    val dealUrl: String,
    val isATL: Boolean = false,
    val isFree: Boolean = false,
    val isHot: Boolean = false,
    val cachedAt: Long = System.currentTimeMillis(),
    val currency: String = "BRL",
    val voucher: String? = null,
)
