package com.dealhunter.app.core.network.service

import com.dealhunter.app.core.network.dto.hltb.HltbInitDto
import com.dealhunter.app.core.network.dto.hltb.HltbSearchResponseDto
import kotlinx.serialization.json.JsonObject
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

interface HltbApiService {
    @GET("api/find/init")
    suspend fun init(
        @Query("t") timestamp: Long,
    ): HltbInitDto

    @POST("api/find")
    suspend fun search(
        @Header("x-auth-token") token: String,
        @Header("x-hp-key") hpKey: String,
        @Header("x-hp-val") hpVal: String,
        @Body body: JsonObject,
    ): HltbSearchResponseDto
}
