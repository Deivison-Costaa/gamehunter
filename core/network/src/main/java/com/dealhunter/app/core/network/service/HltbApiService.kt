package com.dealhunter.app.core.network.service

import com.dealhunter.app.core.network.dto.hltb.HltbInitDto
import com.dealhunter.app.core.network.dto.hltb.HltbSearchResponseDto
import kotlinx.serialization.json.JsonObject
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query
import retrofit2.http.Url

// Os paths são passados em runtime via @Url para acompanhar rotações do HLTB
// (/api/find → /api/s → /api/seek etc.) sem precisar de um novo release do app.
interface HltbApiService {
    @GET
    suspend fun init(
        @Url url: String,
        @Query("t") timestamp: Long,
    ): HltbInitDto

    @POST
    suspend fun search(
        @Url url: String,
        @Header("x-auth-token") token: String,
        @Header("x-hp-key") hpKey: String,
        @Header("x-hp-val") hpVal: String,
        @Body body: JsonObject,
    ): HltbSearchResponseDto
}
