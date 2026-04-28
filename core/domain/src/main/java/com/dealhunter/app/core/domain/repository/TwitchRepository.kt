package com.dealhunter.app.core.domain.repository

import com.dealhunter.app.core.domain.model.TwitchStreamsSummary

interface TwitchRepository {
    /**
     * Retorna resumo de streams ao vivo pro jogo de título [gameTitle], ou
     * `null` quando: o jogo não existe no catálogo da Twitch, não há streams
     * ao vivo no momento, a chamada de rede falha, o token OAuth está
     * expirado/ausente, ou qualquer outro erro. Callers devem esconder o
     * card pra `null` em vez de mostrar erro.
     */
    suspend fun getStreamsSummary(gameTitle: String): TwitchStreamsSummary?
}
