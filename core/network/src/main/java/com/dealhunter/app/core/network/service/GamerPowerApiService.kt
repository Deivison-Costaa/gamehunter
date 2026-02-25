package com.dealhunter.app.core.network.service

import com.dealhunter.app.core.network.dto.gamerpower.GamerPowerDto
import retrofit2.http.GET
import retrofit2.http.Query

interface GamerPowerApiService {

    @GET("giveaways")
    suspend fun getGiveaways(
        @Query("platform") platform: String? = null,
        @Query("type") type: String? = null,
        @Query("sort-by") sortBy: String? = null,
    ): List<GamerPowerDto>
}
