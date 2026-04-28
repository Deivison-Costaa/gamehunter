package com.dealhunter.app.core.network.dto.protondb

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ProtonDbReportDto(
    @SerialName("tier") val tier: String? = null,
    @SerialName("total") val total: Int = 0,
    @SerialName("confidence") val confidence: String? = null,
    @SerialName("trendingTier") val trendingTier: String? = null,
    @SerialName("bestReportedTier") val bestReportedTier: String? = null,
    @SerialName("score") val score: Double? = null,
)
