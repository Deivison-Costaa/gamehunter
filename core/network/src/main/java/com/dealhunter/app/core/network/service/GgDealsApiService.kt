package com.dealhunter.app.core.network.service

import com.dealhunter.app.core.network.CredentialOverride
import com.dealhunter.app.core.network.dto.ggdeals.GgDealsResponseDto
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

interface GgDealsApiService {
    @GET("v1/prices/by-steam-app-id/")
    suspend fun getPricesBySteamAppId(
        @Query("ids") ids: String,
        @Query("region") region: String = "us",
        @Header(CredentialOverride.KEY) keyOverride: String? = null,
    ): GgDealsResponseDto
}
