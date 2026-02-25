package com.dealhunter.app.core.network.dto.rawg

import kotlinx.serialization.Serializable

@Serializable
data class RawgPagedResponseDto<T>(
    val count: Int = 0,
    val next: String? = null,
    val previous: String? = null,
    val results: List<T> = emptyList(),
)
