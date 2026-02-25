package com.dealhunter.app.core.network.mapper

import com.dealhunter.app.core.domain.model.CriticTier
import com.dealhunter.app.core.domain.model.Game
import com.dealhunter.app.core.network.dto.opencritic.OpenCriticGameDto

object OpenCriticMapper {

    fun Game.enrichWithOpenCritic(dto: OpenCriticGameDto): Game = copy(
        criticScore = criticScore ?: dto.score?.toInt(),
        criticTier = if (criticTier == CriticTier.UNKNOWN) tierFromString(dto.tier) else criticTier,
    )

    private fun tierFromString(tier: String?): CriticTier = when (tier?.lowercase()) {
        "mighty" -> CriticTier.MIGHTY
        "strong" -> CriticTier.STRONG
        "fair" -> CriticTier.FAIR
        "weak" -> CriticTier.WEAK
        else -> CriticTier.UNKNOWN
    }
}
