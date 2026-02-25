package com.dealhunter.app.core.network.dto.itad

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ItadAmountDto(
    val amount: Double = 0.0,
    val amountInt: Int = 0,
    val currency: String = "USD",
)

@Serializable
data class ItadShopRefDto(
    val id: String = "",
    val name: String = "",
)

@Serializable
data class ItadAssetsDto(
    val banner: String? = null,
    @SerialName("banner_square") val bannerSquare: String? = null,
    val boxart: String? = null,
)

@Serializable
data class ItadPlatformDto(
    val id: Int = 0,
    val name: String = "",
)

@Serializable
data class ItadDrmDto(
    val id: Int = 0,
    val name: String = "",
)

@Serializable
data class ItadDealItemDto(
    val shop: ItadShopRefDto = ItadShopRefDto(),
    val price: ItadAmountDto = ItadAmountDto(),
    val regular: ItadAmountDto = ItadAmountDto(),
    val cut: Int = 0,
    val voucher: String? = null,
    val flag: String? = null,
    val drm: List<ItadDrmDto> = emptyList(),
    val platforms: List<ItadPlatformDto> = emptyList(),
    val timestamp: String? = null,
    val url: String = "",
)
