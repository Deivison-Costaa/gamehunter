package com.dealhunter.app.core.network.dto.rawg

import kotlinx.serialization.Serializable

@Serializable
data class RawgScreenshotDto(
    val id: Int,
    val image: String = "",
    val width: Int = 0,
    val height: Int = 0,
)
