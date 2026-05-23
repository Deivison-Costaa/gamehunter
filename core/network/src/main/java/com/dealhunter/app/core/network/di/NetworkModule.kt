package com.dealhunter.app.core.network.di

import com.dealhunter.app.core.network.BuildConfig
import com.dealhunter.app.core.network.interceptor.ApiKeyInterceptor
import com.dealhunter.app.core.network.interceptor.GgDealsApiKeyInterceptor
import com.dealhunter.app.core.network.interceptor.HltbBrowserHeadersInterceptor
import com.dealhunter.app.core.network.interceptor.IgdbAuthInterceptor
import com.dealhunter.app.core.network.interceptor.IgdbTokenAuthenticator
import com.dealhunter.app.core.network.interceptor.RateLimitInterceptor
import com.dealhunter.app.core.network.service.EpicFreeGamesApiService
import com.dealhunter.app.core.network.service.FreeToGameApiService
import com.dealhunter.app.core.network.service.GamerPowerApiService
import com.dealhunter.app.core.network.service.GgDealsApiService
import com.dealhunter.app.core.network.service.HltbApiService
import com.dealhunter.app.core.network.service.HltbEndpointResolver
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
import com.dealhunter.app.core.network.service.TwitchOAuthApiService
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
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    private const val CONNECT_TIMEOUT_S = 10L
    private const val READ_TIMEOUT_S = 15L
    private const val WRITE_TIMEOUT_S = 15L
    private const val CALL_TIMEOUT_S = 30L

    private val json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
        }

    /**
     * Timeouts padronizados. Default do OkHttp é 10s para connect/read/write e
     * **0 (infinito)** para callTimeout — pode pendurar requests por minutos em
     * redes ruins. Aplicado a todos os clientes.
     */
    private fun OkHttpClient.Builder.withDefaultTimeouts(): OkHttpClient.Builder = connectTimeout(CONNECT_TIMEOUT_S, TimeUnit.SECONDS)
        .readTimeout(READ_TIMEOUT_S, TimeUnit.SECONDS)
        .writeTimeout(WRITE_TIMEOUT_S, TimeUnit.SECONDS)
        .callTimeout(CALL_TIMEOUT_S, TimeUnit.SECONDS)

    /**
     * Logging interceptor:
     *  - Em release: nível NONE (evita custo + vazamento).
     *  - Em debug: BASIC, mas com query params sensíveis e headers de auth redacted —
     *    URLs ITAD/GG.deals incluem `?key=<API_KEY>` que iriam para logcat/bug reports.
     */

    /**
     * Em release: NONE (sem custo de serialização e sem risco de vazar dados em logs).
     * Em debug: BASIC com headers sensíveis redacted. Query params com API keys ainda
     * aparecem em debug — aceitável em desenvolvimento. Em release, como o nível é NONE,
     * nenhuma URL é logada.
     */
    @Provides
    @Singleton
    fun provideLoggingInterceptor(): HttpLoggingInterceptor = HttpLoggingInterceptor().apply {
        level =
            if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        redactHeader("Authorization")
        redactHeader("Client-ID")
        redactHeader("X-API-Key")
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
        .withDefaultTimeouts()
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
        .withDefaultTimeouts()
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
        igdbTokenAuthenticator: IgdbTokenAuthenticator,
        loggingInterceptor: HttpLoggingInterceptor,
    ): OkHttpClient = OkHttpClient
        .Builder()
        .withDefaultTimeouts()
        .addInterceptor(igdbAuthInterceptor)
        .authenticator(igdbTokenAuthenticator)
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

    // ── Twitch OAuth (id.twitch.tv) ───────────────────────────────────────────
    // Cliente próprio sem authenticator (evita recursão no refresh).

    @Provides
    @Singleton
    @Named("twitchOAuth")
    fun provideTwitchOAuthOkHttpClient(loggingInterceptor: HttpLoggingInterceptor): OkHttpClient = OkHttpClient
        .Builder()
        .withDefaultTimeouts()
        .addInterceptor(loggingInterceptor)
        .build()

    @Provides
    @Singleton
    fun provideTwitchOAuthApiService(
        @Named("twitchOAuth") client: OkHttpClient,
    ): TwitchOAuthApiService = Retrofit
        .Builder()
        .baseUrl("https://id.twitch.tv/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(TwitchOAuthApiService::class.java)

    // ── Twitch Helix ──────────────────────────────────────────────────────────
    // Reusa IgdbAuthInterceptor + Authenticator: Helix exige exatamente os mesmos
    // headers que a IGDB já injeta.

    @Provides
    @Singleton
    @Named("twitchHelix")
    fun provideTwitchHelixOkHttpClient(
        igdbAuthInterceptor: IgdbAuthInterceptor,
        igdbTokenAuthenticator: IgdbTokenAuthenticator,
        loggingInterceptor: HttpLoggingInterceptor,
    ): OkHttpClient = OkHttpClient
        .Builder()
        .withDefaultTimeouts()
        .addInterceptor(igdbAuthInterceptor)
        .authenticator(igdbTokenAuthenticator)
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
        .withDefaultTimeouts()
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
        .withDefaultTimeouts()
        .addInterceptor(rateLimitInterceptor)
        .addInterceptor(loggingInterceptor)
        // Cookies de bypass do age gate da Steam — sem eles, jogos com conteúdo adulto
        // (ex: The Witcher 3) redirecionam para a página de verificação de idade e o
        // gamehighlight_desktopcarousel com trailers não é encontrado no HTML.
        .addInterceptor { chain ->
            val request = chain
                .request()
                .newBuilder()
                .addHeader("Cookie", "birthtime=628502401; wants_mature_content=1")
                .build()
            chain.proceed(request)
        }.build()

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
        .withDefaultTimeouts()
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
        .withDefaultTimeouts()
        .addInterceptor(hltbBrowserHeadersInterceptor)
        .addInterceptor(loggingInterceptor)
        .build()

    @Provides
    @Singleton
    fun provideHltbEndpointResolver(
        @Named("hltb") client: OkHttpClient,
    ): HltbEndpointResolver = HltbEndpointResolver(client)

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
        .withDefaultTimeouts()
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
