package com.dealhunter.app.core.network.dto.hltb

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class HltbInitDto(
    @SerialName("token") val token: String,
    @SerialName("hpKey") val hpKey: String,
    @SerialName("hpVal") val hpVal: String,
)
