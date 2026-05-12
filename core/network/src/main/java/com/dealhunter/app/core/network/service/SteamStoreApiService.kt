package com.dealhunter.app.core.network.service

import com.dealhunter.app.core.network.dto.steam.SteamAppDetailsEntryDto
import com.dealhunter.app.core.network.dto.steam.SteamPackageDetailsEntryDto
import kotlinx.serialization.json.JsonObject
import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface SteamStoreApiService {
    @GET("/")
    suspend fun getStoreFrontpage(
        @Query("cc") countryCode: String = "br",
        @Query("l") language: String = "brazilian",
    ): ResponseBody

    @GET("api/featuredcategories")
    suspend fun getFeaturedCategories(
        @Query("cc") countryCode: String = "br",
        @Query("l") language: String = "english",
    ): JsonObject

    @GET("api/appdetails")
    suspend fun getAppDetails(
        @Query("appids") appIds: String,
        @Query("cc") countryCode: String = "br",
        // "english" garante que movies[] seja retornado — l=brazilian pode suprimir o campo
        @Query("l") language: String = "english",
    ): Map<String, SteamAppDetailsEntryDto>

    @GET("api/packagedetails")
    suspend fun getPackageDetails(
        @Query("packageids") packageIds: String,
    ): Map<String, SteamPackageDetailsEntryDto>

    // Página da loja do jogo — contém trailers DASH/HLS e screenshots em data-props
    @GET("app/{appId}/")
    suspend fun getAppStorePage(
        @Path("appId") appId: Int,
        @Query("cc") countryCode: String = "br",
        @Query("l") language: String = "english",
    ): ResponseBody
}
