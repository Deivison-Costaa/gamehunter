package com.dealhunter.app.core.network.dto.epic

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class EpicFreeGamesResponseDto(
    val data: EpicDataDto? = null,
)

@Serializable
data class EpicDataDto(
    @SerialName("Catalog") val catalog: EpicCatalogDto? = null,
)

@Serializable
data class EpicCatalogDto(
    val searchStore: EpicSearchStoreDto? = null,
)

@Serializable
data class EpicSearchStoreDto(
    val elements: List<EpicFreeGameDto> = emptyList(),
)

@Serializable
data class EpicFreeGameDto(
    val title: String = "",
    val description: String? = null,
    val keyImages: List<EpicKeyImageDto> = emptyList(),
    val promotions: EpicPromotionsDto? = null,
    val effectiveDate: String? = null,
    val price: EpicPriceDto? = null,
    val urlSlug: String? = null,
)

@Serializable
data class EpicKeyImageDto(
    val type: String = "",
    val url: String = "",
)

@Serializable
data class EpicPromotionsDto(
    val promotionalOffers: List<EpicPromotionWrapperDto> = emptyList(),
    val upcomingPromotionalOffers: List<EpicPromotionWrapperDto> = emptyList(),
)

@Serializable
data class EpicPromotionWrapperDto(
    val promotionalOffers: List<EpicOfferDto> = emptyList(),
)

@Serializable
data class EpicOfferDto(
    val startDate: String? = null,
    val endDate: String? = null,
    val discountSetting: EpicDiscountSettingDto? = null,
)

@Serializable
data class EpicDiscountSettingDto(
    val discountType: String? = null,
    val discountPercentage: Int = 0,
)

@Serializable
data class EpicPriceDto(
    val totalPrice: EpicTotalPriceDto? = null,
)

@Serializable
data class EpicTotalPriceDto(
    val discountPrice: Int = 0,
    val originalPrice: Int = 0,
    val currencyCode: String? = null,
)
