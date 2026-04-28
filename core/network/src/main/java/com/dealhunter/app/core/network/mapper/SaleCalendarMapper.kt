package com.dealhunter.app.core.network.mapper

import com.dealhunter.app.core.domain.model.SaleEvent
import com.dealhunter.app.core.domain.model.SaleEventType
import com.dealhunter.app.core.network.dto.salecalendar.SaleCalendarDto
import com.dealhunter.app.core.network.dto.salecalendar.SaleEventDto
import timber.log.Timber
import java.time.Instant
import java.time.format.DateTimeParseException

fun SaleCalendarDto.toDomainEvents(): List<SaleEvent> = events.mapNotNull { it.toDomainOrNull() }.sortedBy { it.startDate }

fun SaleEventDto.toDomainOrNull(): SaleEvent? {
    val start = parseInstantOrNull(startDate) ?: return null
    val end = parseInstantOrNull(endDate) ?: return null
    if (end.isBefore(start)) return null
    return SaleEvent(
        id = id,
        name = name,
        type = parseType(type),
        platform = platform,
        startDate = start,
        endDate = end,
        emoji = emoji,
        isMajor = isMajor,
    )
}

private fun parseInstantOrNull(raw: String): Instant? = try {
    Instant.parse(raw)
} catch (e: DateTimeParseException) {
    Timber.w(e, "Invalid ISO-8601 instant in sale_calendar.json: %s", raw)
    null
}

private fun parseType(raw: String): SaleEventType = runCatching { SaleEventType.valueOf(raw) }.getOrElse { SaleEventType.UNKNOWN }
