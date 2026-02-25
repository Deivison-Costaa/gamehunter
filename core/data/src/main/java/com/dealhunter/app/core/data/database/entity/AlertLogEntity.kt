package com.dealhunter.app.core.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "alert_log")
data class AlertLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val gameId: String,
    val gameName: String,
    val currentPrice: Double,
    val channels: String = "[]",  // JSON List<String>
    val sentAt: Long = System.currentTimeMillis(),
)
