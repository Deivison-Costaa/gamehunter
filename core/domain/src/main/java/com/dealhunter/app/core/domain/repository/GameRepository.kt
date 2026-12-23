package com.dealhunter.app.core.domain.repository

import androidx.paging.PagingData
import com.dealhunter.app.core.domain.model.AllTimeLow
import com.dealhunter.app.core.domain.model.Deal
import com.dealhunter.app.core.domain.model.Game
import com.dealhunter.app.core.domain.model.GameBundle
import com.dealhunter.app.core.domain.model.GameDlc
import com.dealhunter.app.core.domain.model.GameSubscription
import com.dealhunter.app.core.domain.model.GameTrailer
import com.dealhunter.app.core.domain.model.KeyshopPrice
import com.dealhunter.app.core.domain.model.Price
import com.dealhunter.app.core.domain.model.PriceHistory
import com.dealhunter.app.core.domain.model.SteamAchievements
import com.dealhunter.app.core.domain.model.SteamPackage
import com.dealhunter.app.core.domain.model.SteamUserReviews
import com.dealhunter.app.core.domain.model.Store
import com.dealhunter.app.core.domain.model.StoreCoupons
import com.dealhunter.app.core.domain.pricing.ItadFlag
import kotlinx.coroutines.flow.Flow

interface GameRepository {
    /**
     * Devolve o jogo do cache ou da rede. Se a rede falhar, usa o cache (mesmo vencido); sem cache,
     * lança a falha original para a tela poder mostrar o erro.
     */
    suspend fun getGame(gameId: String): Game?

    /** Lê o jogo diretamente do Room sem TTL — usado para pegar campos enriquecidos após updates parciais. */
    suspend fun getGameCachedOnly(gameId: String): Game?

    fun searchGames(query: String): Flow<PagingData<Game>>

    suspend fun getGamePrices(gameId: String): List<Price>

    suspend fun getGamePricesBatch(gameIds: List<String>): Map<String, List<Price>>

    suspend fun getAllTimeLow(
        gameId: String,
        withWindows: Boolean = true,
        steamAppId: Int? = null,
    ): AllTimeLow?

    /** Menor preço histórico de vários jogos, em blocos de 50 ids por chamada (sem janelas de 1 ano/3 meses). */
    suspend fun getAllTimeLowBatch(gameIds: List<String>): Map<String, AllTimeLow?>

    suspend fun getPriceHistory(gameId: String): List<PriceHistory>

    suspend fun getGameMedia(
        gameId: String,
        title: String,
        steamAppId: Int?,
    ): GameMedia

    suspend fun getSubscriptions(gameId: String): List<GameSubscription>

    suspend fun getBundles(gameId: String): List<GameBundle>

    suspend fun getDlcs(gameId: String): List<GameDlc>

    suspend fun getSteamPackages(gameId: String): List<SteamPackage>

    suspend fun findGameIdBySteamAppId(steamAppId: Int): String?

    suspend fun getSteamUserReviews(steamAppId: Int): SteamUserReviews?

    suspend fun getSteamAchievements(steamAppId: Int): SteamAchievements?

    fun getDeals(filter: DealsFilter = DealsFilter()): Flow<PagingData<Deal>>

    suspend fun getTopDeals(
        limit: Int = 5,
        offset: Int = 0,
    ): List<Deal>

    suspend fun getNewestDeals(
        limit: Int = 10,
        offset: Int = 0,
    ): List<Deal>

    suspend fun getLowestPriceDeals(
        limit: Int = 10,
        offset: Int = 0,
    ): List<Deal>

    suspend fun getAllTimeLowDeals(
        limit: Int = 10,
        offset: Int = 0,
    ): List<Deal>

    suspend fun getPopularDeals(
        limit: Int = 10,
        offset: Int = 0,
    ): List<Deal>

    suspend fun getFreeGames(): List<Deal>

    suspend fun getF2PGames(): List<Game>

    suspend fun getStores(): List<Store>

    suspend fun getCoupons(): List<StoreCoupons>

    suspend fun getKeyshopPrice(steamAppId: Int): KeyshopPrice?

    suspend fun getKeyshopPricesBatch(gameIds: List<String>): Map<String, KeyshopPrice>

    suspend fun getSteamSaleBannerUrls(): List<String>
}

data class GameMedia(
    val screenshots: List<String>,
    val trailers: List<GameTrailer>,
)

data class DealsFilter(
    val minDiscount: Int = 0,
    val minPrice: Double? = null,
    val maxPrice: Double? = null,
    val storeIds: List<String> = emptyList(),
    val sortBy: String = "trending",
    val country: String = "BR",
    val flagFilter: DealFlagFilter = DealFlagFilter.NONE,
    val disabledStores: Set<String> = emptySet(),
)

enum class DealFlagFilter(
    val apiFlag: String?,
) {
    NONE(null),
    HISTORICAL_LOW(ItadFlag.HISTORICAL_LOW),
    NEW_HISTORICAL_LOW(ItadFlag.NEW_HISTORICAL_LOW),
    LOWEST_STORE_PRICE(ItadFlag.STORE_LOW),
}
