package com.dealhunter.app.core.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class SteamCategory(
    val id: Int,
    val description: String,
)
