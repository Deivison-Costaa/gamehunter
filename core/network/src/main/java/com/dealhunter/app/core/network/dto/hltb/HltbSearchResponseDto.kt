package com.dealhunter.app.core.network.dto.hltb

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class HltbSearchResponseDto(
    @SerialName("count") val count: Int = 0,
    @SerialName("data") val data: List<HltbGameDto> = emptyList(),
)
