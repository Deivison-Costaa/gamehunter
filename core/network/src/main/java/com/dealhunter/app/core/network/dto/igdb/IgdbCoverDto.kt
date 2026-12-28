package com.dealhunter.app.core.network.dto.igdb

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class IgdbCoverDto(
    val id: Int = 0,
    @SerialName("image_id") val imageId: String? = null,
)
