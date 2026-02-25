package com.dealhunter.app.core.network.dto.itad

import kotlinx.serialization.Serializable

/** Response from GET /games/info/v2?id=<UUID> */
@Serializable
data class ItadGameInfoDto(
    val id: String,
    val slug: String = "",
    val title: String = "",
    val type: String = "game",
    val mature: Boolean = false,
    val earlyAccess: Boolean = false,
    val achievements: Boolean = false,
    val appid: Int? = null,                              // Steam App ID
    val tags: List<String> = emptyList(),               // genre tags from ITAD
    val assets: ItadGameAssetsDto? = null,
    val developers: List<ItadPersonDto> = emptyList(),  // {id, name} objects, NOT strings
    val publishers: List<ItadPersonDto> = emptyList(),  // {id, name} objects, NOT strings
    val releaseDate: String? = null,
    val reviews: List<ItadReviewItemDto> = emptyList(), // flat list, source = "steam"|"opencritic"
)

/** Assets object in /games/info/v2 — different from ItadAssetsDto used in deals */
@Serializable
data class ItadGameAssetsDto(
    val boxart: String? = null,
    val banner145: String? = null,
    val banner300: String? = null,
    val banner400: String? = null,
    val banner600: String? = null,
)

/** Developer/publisher in /games/info/v2 */
@Serializable
data class ItadPersonDto(
    val id: Int = 0,
    val name: String = "",
)

/** Single review entry in /games/info/v2 reviews list */
@Serializable
data class ItadReviewItemDto(
    val score: Int = 0,
    val source: String = "",   // "steam", "opencritic", "metacritic"
    val count: Int = 0,
    val url: String? = null,
    val text: String? = null,  // only present for Steam, e.g. "Very Positive"
)
