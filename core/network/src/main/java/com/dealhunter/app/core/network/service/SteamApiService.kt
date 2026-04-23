package com.dealhunter.app.core.network.service

import com.dealhunter.app.core.network.dto.steam.SteamGetNewsForAppResponseDto
import com.dealhunter.app.core.network.dto.steam.SteamGetPlayerAchievementsResponseDto
import com.dealhunter.app.core.network.dto.steam.SteamGetPlayerSummariesResponseDto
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
}
