package com.dealhunter.app.core.network.dto.itad

import kotlinx.serialization.Serializable

/** Response item from GET /games/bundles/v2 */
@Serializable
data class ItadBundleDto(
    val id: Long = 0,
    val title: String = "",
    val page: ItadBundlePageDto = ItadBundlePageDto(),
    val url: String = "",
    val isMature: Boolean = false,
    val publish: String? = null,
    val expiry: String? = null,
    val counts: ItadBundleCountsDto? = null,
    val tiers: List<ItadBundleTierDto> = emptyList(),
)

@Serializable
data class ItadBundlePageDto(
    val id: String = "",
    val name: String = "",
)

@Serializable
data class ItadBundleCountsDto(
    val games: Int = 0,
    val media: Int = 0,
)

@Serializable
data class ItadBundleTierDto(
    val price: ItadAmountDto? = null,
    val games: List<ItadGameRefDto> = emptyList(),
)

@Serializable
data class ItadGameRefDto(
    val id: String = "",
    val slug: String = "",
    val title: String = "",
)
