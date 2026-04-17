package com.dealhunter.app.core.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class GameDlc(
    val appId: Int,
    val name: String,
    val headerImageUrl: String?,
    val itadGameId: String? = null,
    val currentPrice: Double? = null,
    val lowestPrice: Double? = null,
    val discount: Int = 0,
    val flag: String? = null,
)
