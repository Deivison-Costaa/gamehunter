package com.dealhunter.app.core.network.dto.rawg

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RawgGameDto(
    val id: Int,
    val name: String = "",
    val slug: String = "",
    @SerialName("background_image") val backgroundImage: String? = null,
    val developers: List<RawgDeveloperDto> = emptyList(),
    val genres: List<RawgGenreDto> = emptyList(),
    val tags: List<RawgTagDto> = emptyList(),
    @SerialName("description_raw") val descriptionRaw: String? = null,
    val metacritic: Int? = null,
    val released: String? = null,
    val rating: Double = 0.0,
)

@Serializable
data class RawgDeveloperDto(
    val id: Int,
    val name: String = "",
    val slug: String = "",
)

@Serializable
data class RawgGenreDto(
    val id: Int,
    val name: String = "",
    val slug: String = "",
)

@Serializable
data class RawgTagDto(
    val id: Int,
    val name: String = "",
    val slug: String = "",
)
