package com.dealhunter.app.core.network.mapper

import com.dealhunter.app.core.domain.model.ProtonDbReport
import com.dealhunter.app.core.domain.model.ProtonTier
import com.dealhunter.app.core.network.dto.protondb.ProtonDbReportDto

object ProtonDbMapper {
    /**
     * Picks the most authoritative tier available, falling back through the
     * three fields ProtonDB exposes. Returns `null` when every field is
     * absent or holds a value we don't understand — callers map this to a
     * hidden UI rather than a "pending" state.
     */
    fun ProtonDbReportDto.toDomain(): ProtonDbReport? {
        val resolved =
            ProtonTier.fromApi(tier)
                ?: ProtonTier.fromApi(bestReportedTier)
                ?: ProtonTier.fromApi(trendingTier)
                ?: return null
        return ProtonDbReport(
            tier = resolved,
            total = total.coerceAtLeast(0),
            confidence = confidence,
        )
    }
}
