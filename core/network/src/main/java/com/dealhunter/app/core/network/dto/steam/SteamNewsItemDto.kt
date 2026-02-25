package com.dealhunter.app.core.network.dto.steam

import kotlinx.serialization.Serializable

@Serializable
data class SteamGetNewsForAppResponseDto(
    val appnews: SteamAppNewsDto,
)

@Serializable
data class SteamAppNewsDto(
    val appid: Int = 0,
    val newsitems: List<SteamNewsItemDto> = emptyList(),
)

@Serializable
data class SteamNewsItemDto(
    val gid: String = "",
    val title: String = "",
    val url: String = "",
    val date: Long = 0L,
    val contents: String? = null,
    val author: String? = null,
    val feedname: String? = null,
)
