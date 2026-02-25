package com.dealhunter.app.core.network.mapper

import com.dealhunter.app.core.domain.model.Game
import com.dealhunter.app.core.network.dto.freetogame.FreeToGameDto

object FreeToGameMapper {

    fun FreeToGameDto.toDomain(): Game = Game(
        id = "f2p-$id",
        title = title,
        coverUrl = thumbnail,
        developer = developer ?: "",
        publisher = publisher ?: "",
        genres = listOfNotNull(genre),
        description = shortDescription ?: "",
        isFree = true,
        gameUrl = gameUrl ?: profileUrl ?: "",
    )
}
