package com.dealhunter.app.core.network.dto.steam

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Top-level response from store.steampowered.com/api/appdetails — keyed by appid string */
typealias SteamAppDetailsResponseDto = Map<String, SteamAppDetailsEntryDto>

@Serializable
data class SteamAppDetailsEntryDto(
    val success: Boolean = false,
    val data: SteamAppDetailsDataDto? = null,
)

@Serializable
data class SteamAppDetailsDataDto(
    val type: String = "",
    val name: String = "",
    @SerialName("steam_appid") val steamAppId: Int = 0,
    val dlc: List<Int> = emptyList(),
    @SerialName("header_image") val headerImage: String? = null,
    @SerialName("package_groups") val packageGroups: List<SteamPackageGroupDto> = emptyList(),
)

@Serializable
data class SteamPackageGroupDto(
    val name: String = "",
    val title: String = "",
    val subs: List<SteamSubDto> = emptyList(),
)

@Serializable
data class SteamSubDto(
    val packageid: Int = 0,
    @SerialName("percent_savings_text") val percentSavingsText: String = "",
    @SerialName("percent_savings") val percentSavings: Int = 0,
    @SerialName("option_text") val optionText: String = "",
    @SerialName("is_free_license") val isFreeLicense: Boolean = false,
    @SerialName("price_in_cents_with_discount") val priceInCentsWithDiscount: Int = 0,
)

/** Response from store.steampowered.com/api/packagedetails — keyed by packageid string */
typealias SteamPackageDetailsResponseDto = Map<String, SteamPackageDetailsEntryDto>

@Serializable
data class SteamPackageDetailsEntryDto(
    val success: Boolean = false,
    val data: SteamPackageDetailsDataDto? = null,
)

@Serializable
data class SteamPackageDetailsDataDto(
    val name: String = "",
    @SerialName("header_image") val headerImage: String? = null,
    @SerialName("small_logo") val smallLogo: String? = null,
    val apps: List<SteamPackageAppDto> = emptyList(),
)

@Serializable
data class SteamPackageAppDto(
    val id: Int = 0,
    val name: String = "",
)
