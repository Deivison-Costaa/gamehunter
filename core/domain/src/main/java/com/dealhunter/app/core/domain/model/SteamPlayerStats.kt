package com.dealhunter.app.core.domain.model

data class SteamPlayerStats(
    val playersNow: Int,
    val peak24h: Int? = null,
    val peak30d: Int? = null,
    val peakAllTime: Int? = null,
)
