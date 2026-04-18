package com.dealhunter.app.core.domain.model

import androidx.compose.runtime.Immutable
import java.time.Instant

@Immutable
data class SavedGame(
    val id: String,
    val gameId: String,
    val title: String,
    val developer: String = "",
    val description: String = "",
    val coverUrl: String?,
    val localCoverPath: String? = null,
    val localScreenshotPaths: List<String> = emptyList(),
    val prices: List<Price> = emptyList(),
    val allTimeLow: AllTimeLow? = null,
    val criticScore: Int? = null,
    val criticTier: CriticTier = CriticTier.UNKNOWN,
    val personalNote: String = "",
    val savedAt: Instant,
    val pricesUpdatedAt: Instant? = null,
    val hasFreshPrices: Boolean = false,
    val tags: List<String> = emptyList(),
    val keyshopPrice: Double? = null,
    val keyshopCurrency: String? = null,
    val ignoreKeyshopFromBestPrice: Boolean = false,
)
