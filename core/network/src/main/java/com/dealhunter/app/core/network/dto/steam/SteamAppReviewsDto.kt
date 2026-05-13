package com.dealhunter.app.core.network.dto.steam

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SteamAppReviewsResponseDto(
    val success: Int = 0,
    @SerialName("query_summary") val querySummary: SteamReviewSummaryDto? = null,
)

@Serializable
data class SteamReviewSummaryDto(
    @SerialName("review_score") val reviewScore: Int = 0,
    @SerialName("review_score_desc") val reviewScoreDesc: String = "",
    @SerialName("total_positive") val totalPositive: Int = 0,
    @SerialName("total_negative") val totalNegative: Int = 0,
    @SerialName("total_reviews") val totalReviews: Int = 0,
)
