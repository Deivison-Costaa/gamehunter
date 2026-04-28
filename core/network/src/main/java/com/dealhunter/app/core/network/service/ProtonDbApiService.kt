package com.dealhunter.app.core.network.service

import com.dealhunter.app.core.network.dto.protondb.ProtonDbReportDto
import retrofit2.http.GET
import retrofit2.http.Path

interface ProtonDbApiService {
    @GET("api/v1/reports/summaries/{appId}.json")
    suspend fun getReport(
        @Path("appId") appId: Int,
    ): ProtonDbReportDto
}
