package com.dealhunter.app.core.network.mapper

import com.dealhunter.app.core.domain.model.HltbTimes
import com.dealhunter.app.core.network.dto.hltb.HltbGameDto

object HltbMapper {
    private const val SECONDS_PER_HOUR = 3600.0

    fun HltbGameDto.toDomain(confidence: Float): HltbTimes =
        HltbTimes(
            matchedName = gameName,
            releaseYear = releaseWorld?.takeIf { it > 0 },
            mainHours = compMainSeconds.toHoursOrNull(),
            mainPlusHours = compPlusSeconds.toHoursOrNull(),
            completionistHours = comp100Seconds.toHoursOrNull(),
            confidence = confidence,
        )

    private fun Long.toHoursOrNull(): Double? =
        if (this > 0) this / SECONDS_PER_HOUR else null
}
