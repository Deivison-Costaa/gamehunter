package com.dealhunter.app.core.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class GameTrailer(
    val name: String,
    val thumbnailUrl: String,
    val mp4Url: String,
)
