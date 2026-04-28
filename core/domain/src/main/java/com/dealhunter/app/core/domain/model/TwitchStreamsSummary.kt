package com.dealhunter.app.core.domain.model

/**
 * Resumo agregado de streams Twitch ao vivo pra um jogo.
 *
 * `streamCount` é a contagem do top-100 retornado pela Helix em uma chamada;
 * jogos com mais de 100 lives simultâneos são raros e o ganho de paginar
 * não compensa o custo de rede. `gameName` vem da resposta da Helix e é
 * usado pra montar a URL do diretório (`twitch.tv/directory/game/{name}`).
 */
data class TwitchStreamsSummary(
    val streamCount: Int,
    val totalViewers: Int,
    val gameName: String,
)
