package com.dealhunter.app.core.network.mapper

import com.dealhunter.app.core.domain.model.TwitchStreamsSummary
import com.dealhunter.app.core.network.dto.twitch.TwitchGameDto
import com.dealhunter.app.core.network.dto.twitch.TwitchGamesResponseDto
import com.dealhunter.app.core.network.dto.twitch.TwitchStreamsResponseDto

object TwitchHelixMapper {
    /**
     * Pega o primeiro match da resposta `/helix/games?name=X`. Helix faz match
     * case-insensitive exato, então em geral só vem 0 ou 1 resultado.
     */
    fun TwitchGamesResponseDto.firstGame(): TwitchGameDto? = games.firstOrNull { it.id.isNotBlank() }

    /**
     * Agrega lista de streams num resumo. Retorna `null` quando não há streams
     * ao vivo — caller deve esconder o card. Soma viewers do top-100; jogos
     * com >100 lives simultâneos são raros e o ganho de paginar não compensa.
     *
     * [fallbackGameName] é usado quando a resposta não traz `game_name`
     * (caso defensivo — Helix sempre retorna, mas DTOs preveem string vazia).
     */
    fun TwitchStreamsResponseDto.toSummary(fallbackGameName: String): TwitchStreamsSummary? {
        if (streams.isEmpty()) return null
        val gameName = streams.firstOrNull { it.gameName.isNotBlank() }?.gameName ?: fallbackGameName
        return TwitchStreamsSummary(
            streamCount = streams.size,
            totalViewers = streams.sumOf { it.viewerCount },
            gameName = gameName,
        )
    }
}
