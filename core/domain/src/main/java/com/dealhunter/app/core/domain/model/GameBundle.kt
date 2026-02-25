package com.dealhunter.app.core.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class GameBundle(
    val id: Long,
    val title: String,
    val storeName: String,
    val url: String,
    val expiry: Long?,       // epoch millis, null = no expiry
    val gameCount: Int,
    val lowestTierPrice: Double?,  // price of the cheapest tier that includes this game
)
