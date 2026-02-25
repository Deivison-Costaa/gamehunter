package com.dealhunter.app.core.domain.model

import androidx.compose.runtime.Immutable
import java.time.Instant

@Immutable
data class WishlistItem(
    val id: String,
    val gameId: String,
    val title: String,
    val coverUrl: String?,
    val currentPrice: Double?,
    val targetPrice: Double,
    val regularPrice: Double?,
    val alertChannels: Set<AlertChannel> = setOf(AlertChannel.PUSH),
    val addedAt: Instant,
    val lastAlertAt: Instant? = null,
    val isAlertActive: Boolean = true,
)

enum class AlertChannel { PUSH, EMAIL, WHATSAPP }
