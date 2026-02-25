package com.dealhunter.app.core.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class GameSubscription(
    val id: String,
    val name: String,
    val leaving: Long? = null,  // epoch millis — null means it's staying indefinitely
)
