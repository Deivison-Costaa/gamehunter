package com.dealhunter.app.core.network.service

import com.dealhunter.app.core.network.dto.steam.SteamAppDetailsEntryDto
import com.dealhunter.app.core.network.dto.steam.SteamAppReviewsResponseDto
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

    @GET("appreviews/{appId}")
    suspend fun getAppReviews(
        @Path("appId") appId: Int,
        @Query("json") json: Int = 1,
        @Query("filter") filter: String = "all",
        @Query("purchase_type") purchaseType: String = "steam",
        @Query("language") language: String = "all",
        @Query("review_type") reviewType: String = "all",
        @Query("num_per_page") numPerPage: Int = 0,
        @Query("filter_offtopic_activity") filterOfftopicActivity: Int = 1,
    ): SteamAppReviewsResponseDto

    // Página da loja do jogo — contém trailers DASH/HLS e screenshots em data-props
    @GET("app/{appId}/")
    suspend fun getAppStorePage(
        @Path("appId") appId: Int,
        @Query("cc") countryCode: String = "br",
        @Query("l") language: String = "english",
    ): ResponseBody
}
