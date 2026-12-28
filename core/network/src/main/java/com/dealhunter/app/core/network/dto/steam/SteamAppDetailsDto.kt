package com.dealhunter.app.core.network.dto.steam

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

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
    @SerialName("short_description") val shortDescription: String? = null,
    @SerialName("detailed_description") val detailedDescription: String? = null,
    // Steam retorna [] (array) quando não há requisitos, e {"minimum":...,"recommended":...} quando há.
    // JsonElement? tolera ambos sem quebrar a desserialização.
    @SerialName("pc_requirements") val pcRequirements: JsonElement? = null,
    val dlc: List<Int> = emptyList(),
    @SerialName("header_image") val headerImage: String? = null,
    @SerialName("package_groups") val packageGroups: List<SteamPackageGroupDto> = emptyList(),
    val screenshots: List<SteamScreenshotDto> = emptyList(),
    val movies: List<SteamMovieDto> = emptyList(),
    val categories: List<SteamCategoryDto> = emptyList(),
    val achievements: SteamAppAchievementsDto? = null,
    @SerialName("price_overview") val priceOverview: SteamPriceOverviewDto? = null,
)

@Serializable
data class SteamPriceOverviewDto(
    val currency: String = "",
    /** Preço cheio em centavos da moeda local (ex: BRL 19990 = R$ 199,90). */
    val initial: Int = 0,
    /** Preço atual em centavos. `final` é reservada em Kotlin — mapeada via @SerialName. */
    @SerialName("final") val finalPrice: Int = 0,
    @SerialName("discount_percent") val discountPercent: Int = 0,
)

@Serializable
data class SteamCategoryDto(
    val id: Int = 0,
    val description: String = "",
)

@Serializable
data class SteamAppAchievementsDto(
    val total: Int = 0,
    val highlighted: List<SteamHighlightedAchievementDto> = emptyList(),
)

@Serializable
data class SteamHighlightedAchievementDto(
    val name: String = "",
    val path: String = "",
)

@Serializable
data class SteamScreenshotDto(
    val id: Int = 0,
    @SerialName("path_thumbnail") val pathThumbnail: String = "",
    @SerialName("path_full") val pathFull: String = "",
)

@Serializable
data class SteamMovieDto(
    val id: Int = 0,
    val name: String = "",
    val thumbnail: String = "",
    // A Steam retorna false (booleano) quando o formato não está disponível.
    // Usar JsonElement? para não quebrar a desserialização — tratado em fetchSteamMedia.
    val webm: JsonElement? = null,
    val mp4: JsonElement? = null,
    val highlight: Boolean = false,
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

/** Extrai o texto de "minimum" ou "recommended" de pc_requirements, tolerando o caso [] da Steam. */
fun JsonElement?.extractRequirementString(key: String): String? {
    if (this == null) return null
    return try {
        this.jsonObject[key]
            ?.jsonPrimitive
            ?.contentOrNull
            ?.takeIf { it.isNotEmpty() }
    } catch (_: Exception) {
        null
    }
}
