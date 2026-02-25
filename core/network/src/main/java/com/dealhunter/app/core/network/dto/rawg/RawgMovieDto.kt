package com.dealhunter.app.core.network.dto.rawg

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RawgMovieDto(
    val id: Int,
    val name: String = "",
    val preview: String? = null,
    val data: RawgMovieDataDto? = null,
)

@Serializable
data class RawgMovieDataDto(
    @SerialName("480") val p480: String? = null,
    val max: String? = null,
)
