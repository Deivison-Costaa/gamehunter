package com.dealhunter.app.core.network.dto.igdb

import kotlinx.serialization.Serializable

@Serializable
data class IgdbGameDto(
    val id: Int = 0,
    val name: String? = null,
    val summary: String? = null,
    val cover: IgdbCoverDto? = null,
    val screenshots: List<IgdbCoverDto> = emptyList(),
    val videos: List<IgdbVideoDto> = emptyList(),
    val first_release_date: Long? = null,
    val involved_companies: List<IgdbInvolvedCompanyDto> = emptyList(),
    val genres: List<IgdbGenreDto> = emptyList(),
)

@Serializable
data class IgdbInvolvedCompanyDto(
    val id: Int = 0,
    val company: IgdbCompanyDto? = null,
    val developer: Boolean = false,
    val publisher: Boolean = false,
)

@Serializable
data class IgdbCompanyDto(
    val id: Int = 0,
    val name: String? = null,
)

@Serializable
data class IgdbGenreDto(
    val id: Int = 0,
    val name: String? = null,
)
