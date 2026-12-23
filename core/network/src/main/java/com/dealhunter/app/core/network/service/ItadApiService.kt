package com.dealhunter.app.core.network.service

import com.dealhunter.app.core.network.CredentialOverride
import com.dealhunter.app.core.network.dto.itad.ItadBundleDto
import com.dealhunter.app.core.network.dto.itad.ItadDealsResponseDto
import com.dealhunter.app.core.network.dto.itad.ItadGameDto
import com.dealhunter.app.core.network.dto.itad.ItadGameInfoDto
import com.dealhunter.app.core.network.dto.itad.ItadGameLookupDto
import com.dealhunter.app.core.network.dto.itad.ItadHistoryLowDto
import com.dealhunter.app.core.network.dto.itad.ItadOverviewResponseDto
import com.dealhunter.app.core.network.dto.itad.ItadPopularGameDto
import com.dealhunter.app.core.network.dto.itad.ItadPriceDto
import com.dealhunter.app.core.network.dto.itad.ItadPriceHistoryEntryDto
import com.dealhunter.app.core.network.dto.itad.ItadShopDto
import com.dealhunter.app.core.network.dto.itad.ItadStoreLowResponseDto
import com.dealhunter.app.core.network.dto.itad.ItadSubsResponseDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface ItadApiService {
    @GET("games/search/v1")
    suspend fun searchGames(
        @Query("title") title: String,
        @Query("results") results: Int = 20,
        @Header(CredentialOverride.KEY) keyOverride: String? = null,
    ): List<ItadGameDto>

    @POST("games/prices/v3")
    suspend fun getPrices(
        @Query("country") country: String = "BR",
        @Query("deals") deals: Boolean? = null,
        @Query("shops") shops: String? = null,
        @Query("vouchers") vouchers: Boolean? = null,
        @Body ids: List<String>,
    ): List<ItadPriceDto>

    @POST("games/overview/v2")
    suspend fun getOverview(
        @Query("country") country: String = "BR",
        @Body ids: List<String>,
    ): ItadOverviewResponseDto

    @GET("deals/v2")
    suspend fun getDeals(
        @Query("offset") offset: Int = 0,
        @Query("limit") limit: Int = 20,
        @Query("sort") sort: String = "trending",
        @Query("shops") shops: String? = null,
        @Query("country") country: String = "BR",
        @Query("vouchers") vouchers: Boolean? = null,
    ): ItadDealsResponseDto

    @GET("games/info/v2")
    suspend fun getGameInfo(
        @Query("id") id: String,
    ): ItadGameInfoDto

    @POST("games/historylow/v1")
    suspend fun getHistoryLow(
        @Query("country") country: String = "BR",
        @Body ids: List<String>,
    ): List<ItadHistoryLowDto>

    /** Per-store historical low prices */
    @POST("games/storelow/v2")
    suspend fun getStoreLow(
        @Query("country") country: String = "BR",
        @Body ids: List<String>,
    ): List<ItadStoreLowResponseDto>

    /** Full price-change history log (GET v2). Retorna um array direto de datapoints. */
    @GET("games/history/v2")
    suspend fun getPriceHistory(
        @Query("id") id: String,
        @Query("country") country: String = "BR",
        @Query("since") since: String? = null,
    ): List<ItadPriceHistoryEntryDto>

    /** Subscription services that include this game (Game Pass, EA Play, etc.) */
    @POST("games/subs/v1")
    suspend fun getSubscriptions(
        @Body ids: List<String>,
    ): List<ItadSubsResponseDto>

    /** Look up a game by its Steam App ID — exact match */
    @GET("games/lookup/v1")
    suspend fun lookupGameByAppId(
        @Query("appid") appId: Int,
    ): ItadGameLookupDto

    /**
     * Look up a game by exact title. Diferente de [searchGames], encontra jogos deslistados
     * (ex.: Jump Force) que o índice de busca do ITAD omite por não terem disponibilidade atual.
     */
    @GET("games/lookup/v1")
    suspend fun lookupGameByTitle(
        @Query("title") title: String,
    ): ItadGameLookupDto

    /** Converte IDs específicos de loja (ex: "sub/123", "app/456") para ITAD game UUIDs — batch */
    @POST("lookup/id/shop/{shopId}/v1")
    suspend fun lookupGameIdsByShopIds(
        @Path("shopId") shopId: Int,
        @Body shopIds: List<String>,
    ): Map<String, String?>

    /** Active bundles that include this game */
    @GET("games/bundles/v2")
    suspend fun getBundles(
        @Query("id") id: String,
        @Query("country") country: String = "BR",
    ): List<ItadBundleDto>

    @GET("service/shops/v1")
    suspend fun getShops(): List<ItadShopDto>

    /** Most popular games by waitlist + collection count */
    @GET("stats/most-popular/v1")
    suspend fun getMostPopular(
        @Query("offset") offset: Int = 0,
        @Query("limit") limit: Int = 100,
    ): List<ItadPopularGameDto>
}
