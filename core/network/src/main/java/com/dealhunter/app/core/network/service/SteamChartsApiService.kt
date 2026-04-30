package com.dealhunter.app.core.network.service

import retrofit2.http.GET
import retrofit2.http.Path

interface SteamChartsApiService {
    @GET("app/{appId}/chart-data.json")
    suspend fun getChartData(
        @Path("appId") appId: Int,
    ): List<List<Double>>
}
