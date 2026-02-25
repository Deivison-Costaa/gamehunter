package com.dealhunter.app.core.network.service

import com.dealhunter.app.core.network.dto.opencritic.OpenCriticGameDto
import com.dealhunter.app.core.network.dto.opencritic.OpenCriticSearchResultDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface OpenCriticApiService {

    @GET("game/search")
    suspend fun search(
        @Query("criteria") criteria: String,
    ): List<OpenCriticSearchResultDto>

    @GET("game/{id}")
    suspend fun getGame(
        @Path("id") id: Int,
    ): OpenCriticGameDto
}
