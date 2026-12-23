package com.dealhunter.app.core.network.service

import com.dealhunter.app.core.network.CredentialOverride
import com.dealhunter.app.core.network.dto.twitch.TwitchGamesResponseDto
import com.dealhunter.app.core.network.dto.twitch.TwitchStreamsResponseDto
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

/**
 * Twitch Helix API. Headers `Client-ID` + `Authorization: Bearer` são
 * injetados pelo `IgdbAuthInterceptor` reaproveitado (mesmo OAuth Twitch
 * que a IGDB já usa). Sem auth → endpoint responde 401, repo trata como
 * falha graciosa.
 */
interface TwitchHelixApiService {
    /** Resolve o Twitch game id pelo nome do jogo (case-insensitive, exact match). */
    @GET("games")
    suspend fun getGames(
        @Query("name") name: String,
        @Header(CredentialOverride.CLIENT_ID) clientIdOverride: String? = null,
        @Header(CredentialOverride.TOKEN) tokenOverride: String? = null,
    ): TwitchGamesResponseDto

    /** Lista até [first] streams ao vivo pra um Twitch game id. */
    @GET("streams")
    suspend fun getStreams(
        @Query("game_id") gameId: String,
        @Query("first") first: Int = 100,
    ): TwitchStreamsResponseDto
}
