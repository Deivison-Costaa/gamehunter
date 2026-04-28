package com.dealhunter.app.core.domain.model

import androidx.compose.runtime.Immutable
import java.time.Instant

@Immutable
data class SaleEvent(
    val id: String,
    val name: String,
    val type: SaleEventType,
    val platform: String,
    val startDate: Instant,
    val endDate: Instant,
    val emoji: String,
    val isMajor: Boolean,
) {
    fun status(now: Instant): SaleEventStatus = when {
        now.isBefore(startDate) -> SaleEventStatus.UPCOMING
        now.isAfter(endDate) -> SaleEventStatus.RECENT
        else -> SaleEventStatus.ONGOING
    }
}

enum class SaleEventStatus { ONGOING, UPCOMING, RECENT }
