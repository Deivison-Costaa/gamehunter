package com.dealhunter.app.core.network.service

import com.dealhunter.app.core.network.dto.steam.SteamGetNewsForAppResponseDto
import com.dealhunter.app.core.network.dto.steam.SteamGetPlayerAchievementsResponseDto
import com.dealhunter.app.core.network.dto.steam.SteamGetPlayerSummariesResponseDto
import com.dealhunter.app.core.network.dto.steam.SteamGetSchemaForGameResponseDto
import com.dealhunter.app.core.network.dto.steam.SteamGlobalAchievementPercentsResponseDto
import com.dealhunter.app.core.network.dto.steam.SteamPlayerServiceAchievementsResponseDto
import kotlinx.serialization.json.JsonObject
import retrofit2.http.GET
import retrofit2.http.Query

interface SteamApiService {
    @GET("IMarketingMessagesService/GetActiveMarketingMessages/v1/")
    suspend fun getActiveMarketingMessages(
        @Query("input_json") inputJson: String,
    ): JsonObject

    @GET("ISteamUser/GetPlayerSummaries/v2/")
    suspend fun getPlayerSummaries(
        @Query("key") key: String,
        @Query("steamids") steamIds: String,
    ): SteamGetPlayerSummariesResponseDto

    @GET("ISteamUserStats/GetPlayerAchievements/v0001/")
    suspend fun getPlayerAchievements(
        @Query("appid") appId: Int,
        @Query("key") key: String,
        @Query("steamid") steamId: String,
    ): SteamGetPlayerAchievementsResponseDto

    @GET("ISteamNews/GetNewsForApp/v0002/")
    suspend fun getNewsForApp(
        @Query("appid") appId: Int,
        @Query("count") count: Int = 10,
        @Query("maxlength") maxLength: Int = 300,
    ): SteamGetNewsForAppResponseDto

    @GET("ISteamUserStats/GetSchemaForGame/v2/")
    suspend fun getSchemaForGame(
        @Query("key") key: String,
        @Query("appid") appId: Int,
        @Query("l") language: String = "brazilian",
    ): SteamGetSchemaForGameResponseDto

    // Não requer API key — retorna % global de desbloqueio de cada conquista
    @GET("ISteamUserStats/GetGlobalAchievementPercentagesForApp/v0001/")
    suspend fun getGlobalAchievementPercentages(
        @Query("gameid") gameId: Int,
    ): SteamGlobalAchievementPercentsResponseDto

    // Não requer API key — retorna TODAS as conquistas com descrições ocultas, nomes
    // localizados, ícones e % de desbloqueio global. Substitui GetSchemaForGame para este fim.
    @GET("IPlayerService/GetGameAchievements/v1/")
    suspend fun getGameAchievements(
        @Query("appid") appId: Int,
        @Query("language") language: String = "brazilian",
    ): SteamPlayerServiceAchievementsResponseDto
}
