package com.dealhunter.app.core.network.dto.steam

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SteamSpotlightItemDto(
    val name: String = "",
    @SerialName("large_capsule_image") val largeCapsuleImage: String? = null,
    @SerialName("header_image") val headerImage: String? = null,
    val url: String? = null,
)
