package com.dealhunter.app.core.network.di

import com.dealhunter.app.core.network.interceptor.ApiKeyInterceptor
import com.dealhunter.app.core.network.interceptor.GgDealsApiKeyInterceptor
import com.dealhunter.app.core.network.interceptor.HltbBrowserHeadersInterceptor
import com.dealhunter.app.core.network.interceptor.IgdbAuthInterceptor
import com.dealhunter.app.core.network.interceptor.RateLimitInterceptor
import com.dealhunter.app.core.network.service.EpicFreeGamesApiService
import com.dealhunter.app.core.network.service.FreeToGameApiService
import com.dealhunter.app.core.network.service.GamerPowerApiService
import com.dealhunter.app.core.network.service.GgDealsApiService
import com.dealhunter.app.core.network.service.HltbApiService
import com.dealhunter.app.core.network.service.IgdbApiService
import com.dealhunter.app.core.network.service.ItadApiService
import com.dealhunter.app.core.network.service.OpenCriticApiService
import com.dealhunter.app.core.network.service.ProtonDbApiService
import com.dealhunter.app.core.network.service.RawgApiService
import com.dealhunter.app.core.network.service.SaleCalendarApiService
import com.dealhunter.app.core.network.service.SteamApiService
import com.dealhunter.app.core.network.service.SteamChartsApiService
import com.dealhunter.app.core.network.service.SteamCurrentPlayersApiService
import com.dealhunter.app.core.network.service.SteamStoreApiService
import com.dealhunter.app.core.network.service.TwitchHelixApiService
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    private val json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
        }

    @Provides
    @Singleton
    fun provideLoggingInterceptor(): HttpLoggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
    }

    // ── ITAD ──────────────────────────────────────────────────────────────────

    @Provides
    @Singleton
    @Named("itad")
    fun provideItadOkHttpClient(
        apiKeyInterceptor: ApiKeyInterceptor,
        rateLimitInterceptor: RateLimitInterceptor,
        loggingInterceptor: HttpLoggingInterceptor,
    ): OkHttpClient = OkHttpClient
        .Builder()
        .addInterceptor(apiKeyInterceptor)
        .addInterceptor(rateLimitInterceptor)
        .addInterceptor(loggingInterceptor)
        .build()

    @Provides
    @Singleton
    fun provideItadApiService(
        @Named("itad") client: OkHttpClient,
    ): ItadApiService = Retrofit
        .Builder()
        .baseUrl("https://api.isthereanydeal.com/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(ItadApiService::class.java)

    // ── RAWG ──────────────────────────────────────────────────────────────────

    @Provides
    @Singleton
    @Named("rawg")
    fun provideRawgOkHttpClient(loggingInterceptor: HttpLoggingInterceptor): OkHttpClient = OkHttpClient
        .Builder()
        .addInterceptor(loggingInterceptor)
        .build()

    @Provides
    @Singleton
    fun provideRawgApiService(
        @Named("rawg") client: OkHttpClient,
    ): RawgApiService = Retrofit
        .Builder()
        .baseUrl("https://api.rawg.io/api/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(RawgApiService::class.java)

    // ── IGDB ──────────────────────────────────────────────────────────────────

    @Provides
    @Singleton
    @Named("igdb")
    fun provideIgdbOkHttpClient(
        igdbAuthInterceptor: IgdbAuthInterceptor,
        loggingInterceptor: HttpLoggingInterceptor,
    ): OkHttpClient = OkHttpClient
        .Builder()
        .addInterceptor(igdbAuthInterceptor)
        .addInterceptor(loggingInterceptor)
        .build()

    @Provides
    @Singleton
    fun provideIgdbApiService(
        @Named("igdb") client: OkHttpClient,
    ): IgdbApiService = Retrofit
        .Builder()
        .baseUrl("https://api.igdb.com/v4/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(IgdbApiService::class.java)

    // ── Twitch Helix ──────────────────────────────────────────────────────────
    // Reusa IgdbAuthInterceptor: Helix exige exatamente os mesmos headers
    // (Client-ID + Authorization: Bearer) que a IGDB já injeta. Token OAuth
    // Twitch é compartilhado entre IGDB e Helix.

    @Provides
    @Singleton
    @Named("twitchHelix")
    fun provideTwitchHelixOkHttpClient(
        igdbAuthInterceptor: IgdbAuthInterceptor,
        loggingInterceptor: HttpLoggingInterceptor,
    ): OkHttpClient = OkHttpClient
        .Builder()
        .addInterceptor(igdbAuthInterceptor)
        .addInterceptor(loggingInterceptor)
        .build()

    @Provides
    @Singleton
    fun provideTwitchHelixApiService(
        @Named("twitchHelix") client: OkHttpClient,
    ): TwitchHelixApiService = Retrofit
        .Builder()
        .baseUrl("https://api.twitch.tv/helix/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(TwitchHelixApiService::class.java)

    // ── Steam ─────────────────────────────────────────────────────────────────

    @Provides
    @Singleton
    @Named("steam")
    fun provideSteamOkHttpClient(loggingInterceptor: HttpLoggingInterceptor): OkHttpClient = OkHttpClient
        .Builder()
        .addInterceptor(loggingInterceptor)
        .build()

    @Provides
    @Singleton
    fun provideSteamApiService(
        @Named("steam") client: OkHttpClient,
    ): SteamApiService = Retrofit
        .Builder()
        .baseUrl("https://api.steampowered.com/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(SteamApiService::class.java)

    // ── Steam Store ───────────────────────────────────────────────────────────

    @Provides
    @Singleton
    @Named("steamStore")
    fun provideSteamStoreOkHttpClient(
        rateLimitInterceptor: RateLimitInterceptor,
        loggingInterceptor: HttpLoggingInterceptor,
    ): OkHttpClient = OkHttpClient
        .Builder()
        .addInterceptor(rateLimitInterceptor)
        .addInterceptor(loggingInterceptor)
        .build()

    @Provides
    @Singleton
    fun provideSteamStoreApiService(
        @Named("steamStore") client: OkHttpClient,
    ): SteamStoreApiService = Retrofit
        .Builder()
        .baseUrl("https://store.steampowered.com/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(SteamStoreApiService::class.java)

    // ── GG.deals ──────────────────────────────────────────────────────────────

    @Provides
    @Singleton
    @Named("ggdeals")
    fun provideGgDealsOkHttpClient(
        ggDealsApiKeyInterceptor: GgDealsApiKeyInterceptor,
        rateLimitInterceptor: RateLimitInterceptor,
        loggingInterceptor: HttpLoggingInterceptor,
    ): OkHttpClient = OkHttpClient
        .Builder()
        .addInterceptor(ggDealsApiKeyInterceptor)
        .addInterceptor(rateLimitInterceptor)
        .addInterceptor(loggingInterceptor)
        .build()

    @Provides
    @Singleton
    fun provideGgDealsApiService(
        @Named("ggdeals") client: OkHttpClient,
    ): GgDealsApiService = Retrofit
        .Builder()
        .baseUrl("https://api.gg.deals/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(GgDealsApiService::class.java)

    // ── HowLongToBeat ─────────────────────────────────────────────────────────

    @Provides
    @Singleton
    @Named("hltb")
    fun provideHltbOkHttpClient(
        hltbBrowserHeadersInterceptor: HltbBrowserHeadersInterceptor,
        loggingInterceptor: HttpLoggingInterceptor,
    ): OkHttpClient = OkHttpClient
        .Builder()
        .addInterceptor(hltbBrowserHeadersInterceptor)
        .addInterceptor(loggingInterceptor)
        .build()

    @Provides
    @Singleton
    fun provideHltbApiService(
        @Named("hltb") client: OkHttpClient,
    ): HltbApiService = Retrofit
        .Builder()
        .baseUrl("https://howlongtobeat.com/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(HltbApiService::class.java)

    // ── Default OkHttpClient (OpenCritic, Epic, FreeToGame, GamerPower) ───────

    @Provides
    @Singleton
    @Named("default")
    fun provideDefaultOkHttpClient(loggingInterceptor: HttpLoggingInterceptor): OkHttpClient = OkHttpClient
        .Builder()
        .addInterceptor(loggingInterceptor)
        .build()

    @Provides
    @Singleton
    fun provideOpenCriticApiService(
        @Named("default") client: OkHttpClient,
    ): OpenCriticApiService = Retrofit
        .Builder()
        .baseUrl("https://api.opencritic.com/api/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(OpenCriticApiService::class.java)

    @Provides
    @Singleton
    fun provideEpicFreeGamesApiService(
        @Named("default") client: OkHttpClient,
    ): EpicFreeGamesApiService = Retrofit
        .Builder()
        .baseUrl("https://store-site-backend-static.ak.epicgames.com/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(EpicFreeGamesApiService::class.java)

    @Provides
    @Singleton
    fun provideFreeToGameApiService(
        @Named("default") client: OkHttpClient,
    ): FreeToGameApiService = Retrofit
        .Builder()
        .baseUrl("https://www.freetogame.com/api/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(FreeToGameApiService::class.java)

    @Provides
    @Singleton
    fun provideGamerPowerApiService(
        @Named("default") client: OkHttpClient,
    ): GamerPowerApiService = Retrofit
        .Builder()
        .baseUrl("https://www.gamerpower.com/api/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(GamerPowerApiService::class.java)

    // ── Sale Calendar (raw.githubusercontent.com) ─────────────────────────────

    @Provides
    @Singleton
    fun provideSaleCalendarApiService(
        @Named("default") client: OkHttpClient,
    ): SaleCalendarApiService = Retrofit
        .Builder()
        .baseUrl("https://gist.githubusercontent.com/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(SaleCalendarApiService::class.java)

    // ── ProtonDB (Steam Deck compatibility) ───────────────────────────────────

    @Provides
    @Singleton
    fun provideProtonDbApiService(
        @Named("default") client: OkHttpClient,
    ): ProtonDbApiService = Retrofit
        .Builder()
        .baseUrl("https://www.protondb.com/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(ProtonDbApiService::class.java)

    // ── Steam Charts (jogadores online + picos) ───────────────────────────────

    @Provides
    @Singleton
    fun provideSteamCurrentPlayersApiService(
        @Named("default") client: OkHttpClient,
    ): SteamCurrentPlayersApiService = Retrofit
        .Builder()
        .baseUrl("https://api.steampowered.com/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(SteamCurrentPlayersApiService::class.java)

    @Provides
    @Singleton
    fun provideSteamChartsApiService(
        @Named("default") client: OkHttpClient,
    ): SteamChartsApiService = Retrofit
        .Builder()
        .baseUrl("https://steamcharts.com/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(SteamChartsApiService::class.java)
}
