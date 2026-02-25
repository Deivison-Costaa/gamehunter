package com.dealhunter.app.core.network.service

import com.dealhunter.app.core.network.dto.epic.EpicFreeGamesResponseDto
import retrofit2.http.GET
import retrofit2.http.Query

interface EpicFreeGamesApiService {

    @GET("freeGamesPromotions")
    suspend fun getFreeGames(
        @Query("locale") locale: String = "en-US",
        @Query("country") country: String = "US",
        @Query("allowCountries") allowCountries: String = "US",
    ): EpicFreeGamesResponseDto
}
