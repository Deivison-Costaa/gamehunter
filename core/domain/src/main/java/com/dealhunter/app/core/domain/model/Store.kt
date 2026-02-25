package com.dealhunter.app.core.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class Store(
    val id: String,
    val name: String,
    val logoUrl: String,
    val color: Long = 0xFF00E5C8,
    val dealsCount: Int = 0,
    val isActive: Boolean = true,
)
