package com.dealhunter.app.core.network.dto.opencritic

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class OpenCriticGameDto(
    val id: Int,
    val name: String? = null,
    @SerialName("Score") val score: Double? = null,
    @SerialName("Tier") val tier: String? = null,
    @SerialName("percentRecommended") val percentRecommended: Double? = null,
    @SerialName("numReviews") val numReviews: Int = 0,
    @SerialName("medianScore") val medianScore: Double? = null,
)

@Serializable
data class OpenCriticSearchResultDto(
    val id: Int,
    val name: String? = null,
    val dist: Double? = null,
)
