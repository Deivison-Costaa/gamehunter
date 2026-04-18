package com.dealhunter.app.core.network.dto.ggdeals

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GgDealsResponseDto(
    val success: Boolean = false,
    val data: Map<String, GgDealsGamePriceDto?> = emptyMap(),
)

@Serializable
data class GgDealsGamePriceDto(
    val title: String = "",
    val url: String = "",
    val prices: GgDealsPricesDto? = null,
)

@Serializable
data class GgDealsPricesDto(
    // A API retorna preços como strings (ex: "24.30"), não como números
    @SerialName("currentRetail") val currentRetail: String? = null,
    @SerialName("currentKeyshops") val currentKeyshops: String? = null,
    @SerialName("historicalRetail") val historicalRetail: String? = null,
    @SerialName("historicalKeyshops") val historicalKeyshops: String? = null,
    val currency: String = "USD",
)
