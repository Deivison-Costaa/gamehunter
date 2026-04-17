package com.dealhunter.app.core.network.dto.itad

import kotlinx.serialization.Serializable

/** Response from GET /games/lookup/v1?appid=X */
@Serializable
data class ItadGameLookupDto(
    val found: Boolean = false,
    val game: ItadGameDto? = null,
)
