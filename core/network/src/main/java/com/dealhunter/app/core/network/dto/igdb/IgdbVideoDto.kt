package com.dealhunter.app.core.network.dto.igdb

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class IgdbVideoDto(
    val id: Int,
    val name: String? = null,
    @SerialName("video_id") val videoId: String? = null,
)
