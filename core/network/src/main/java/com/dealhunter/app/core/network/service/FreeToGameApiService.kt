package com.dealhunter.app.core.network.service

import com.dealhunter.app.core.network.dto.freetogame.FreeToGameDto
import retrofit2.http.GET
import retrofit2.http.Query

interface FreeToGameApiService {

    @GET("games")
    suspend fun getGames(
        @Query("platform") platform: String? = null,
        @Query("category") category: String? = null,
        @Query("sort-by") sortBy: String? = null,
    ): List<FreeToGameDto>
}
