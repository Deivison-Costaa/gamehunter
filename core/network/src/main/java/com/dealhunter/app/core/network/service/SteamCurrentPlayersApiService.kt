package com.dealhunter.app.core.network.service

import com.dealhunter.app.core.network.dto.steamplayers.CurrentPlayersResponseDto
import retrofit2.http.GET
import retrofit2.http.Query

interface SteamCurrentPlayersApiService {
    @GET("ISteamUserStats/GetNumberOfCurrentPlayers/v1/")
    suspend fun getCurrentPlayers(
        @Query("appid") appId: Int,
    ): CurrentPlayersResponseDto
}
