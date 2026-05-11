package com.dealhunter.app.core.network.service

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST

/**
 * Endpoint OAuth da Twitch (Client Credentials Grant) usado para renovar o
 * token compartilhado entre IGDB e Twitch Helix. Não exige user consent —
 * apenas client_id + client_secret válidos.
 *
 * Base URL: https://id.twitch.tv/
 */
interface TwitchOAuthApiService {
    @FormUrlEncoded
    @POST("oauth2/token")
    suspend fun fetchToken(
        @Field("client_id") clientId: String,
        @Field("client_secret") clientSecret: String,
        @Field("grant_type") grantType: String = "client_credentials",
    ): TwitchTokenResponse
}

@Serializable
data class TwitchTokenResponse(
    @SerialName("access_token") val accessToken: String = "",
    @SerialName("expires_in") val expiresIn: Long = 0L,
    @SerialName("token_type") val tokenType: String = "",
)
