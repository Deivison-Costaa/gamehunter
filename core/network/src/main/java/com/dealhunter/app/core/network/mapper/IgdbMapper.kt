package com.dealhunter.app.core.network.mapper

import com.dealhunter.app.core.domain.model.Game
import com.dealhunter.app.core.network.dto.igdb.IgdbGameDto

object IgdbMapper {
    private const val IGDB_IMAGE_BASE = "https://images.igdb.com/igdb/image/upload/t_cover_big/"
    private const val IGDB_SCREENSHOT_BASE = "https://images.igdb.com/igdb/image/upload/t_screenshot_med/"

    fun IgdbGameDto.toDomain(): Game = Game(
        id = "igdb-$id",
        title = name ?: "",
        coverUrl = cover?.imageId?.let { "$IGDB_IMAGE_BASE$it.jpg" },
        developer =
            involved_companies
                .firstOrNull { it.developer }
                ?.company
                ?.name ?: "",
        publisher =
            involved_companies
                .firstOrNull { it.publisher }
                ?.company
                ?.name ?: "",
        genres = genres.mapNotNull { it.name },
        description = summary ?: "",
        screenshotUrls =
            screenshots
                .mapNotNull { it.imageId }
                .map { "$IGDB_SCREENSHOT_BASE$it.jpg" },
        trailerUrls =
            videos
                .mapNotNull { it.videoId }
                .map { "https://www.youtube.com/watch?v=$it" },
        igdbId = id,
    )

    /** Enrich an existing Game with IGDB trailer/screenshot data */
    fun Game.enrichWithIgdb(dto: IgdbGameDto): Game = copy(
        coverUrl = coverUrl ?: dto.cover?.imageId?.let { "$IGDB_IMAGE_BASE$it.jpg" },
        screenshotUrls =
            screenshotUrls.ifEmpty {
                dto.screenshots
                    .mapNotNull { it.imageId }
                    .map { "$IGDB_SCREENSHOT_BASE$it.jpg" }
            },
        trailerUrls =
            trailerUrls.ifEmpty {
                dto.videos
                    .mapNotNull { it.videoId }
                    .map { "https://www.youtube.com/watch?v=$it" }
            },
        description = description.ifBlank { dto.summary ?: "" },
    )
}
