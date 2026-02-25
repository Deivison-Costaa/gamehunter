package com.dealhunter.app.core.network.mapper

import com.dealhunter.app.core.domain.model.CriticTier
import com.dealhunter.app.core.domain.model.Game
import com.dealhunter.app.core.network.dto.rawg.RawgGameDto
import com.dealhunter.app.core.network.dto.rawg.RawgScreenshotDto

object RawgMapper {

    fun RawgGameDto.toDomain(): Game = Game(
        id = "rawg-$id",
        title = name,
        coverUrl = backgroundImage,
        developer = developers.firstOrNull()?.name ?: "",
        publisher = developers.drop(1).firstOrNull()?.name ?: "",
        genres = genres.map { it.name },
        tags = tags.take(5).map { it.name },
        description = descriptionRaw ?: "",
        criticScore = metacritic,
        criticTier = metacriticToTier(metacritic),
    )

    /** Enrich an existing Game with RAWG data without overwriting core fields */
    fun Game.enrichWithRawg(dto: RawgGameDto): Game = copy(
        coverUrl = coverUrl ?: dto.backgroundImage,
        developer = developer.ifBlank { dto.developers.firstOrNull()?.name ?: "" },
        genres = genres.ifEmpty { dto.genres.map { it.name } },
        tags = tags.ifEmpty { dto.tags.take(5).map { it.name } },
        description = description.ifBlank { dto.descriptionRaw ?: "" },
        criticScore = criticScore ?: dto.metacritic,
        criticTier = if (criticTier == CriticTier.UNKNOWN) metacriticToTier(dto.metacritic) else criticTier,
    )

    fun List<RawgScreenshotDto>.toScreenshotUrls(): List<String> = map { it.image }

    private fun metacriticToTier(score: Int?): CriticTier = when {
        score == null -> CriticTier.UNKNOWN
        score >= 85 -> CriticTier.MIGHTY
        score >= 70 -> CriticTier.STRONG
        score >= 50 -> CriticTier.FAIR
        else -> CriticTier.WEAK
    }
}
