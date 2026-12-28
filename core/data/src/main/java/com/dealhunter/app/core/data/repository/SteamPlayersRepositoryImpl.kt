package com.dealhunter.app.core.data.repository

import com.dealhunter.app.core.data.util.LruCache
import com.dealhunter.app.core.domain.model.SteamPlayerStats
import com.dealhunter.app.core.domain.repository.SteamPlayersRepository
import com.dealhunter.app.core.network.mapper.SteamChartsMapper.toPeak24h
import com.dealhunter.app.core.network.mapper.SteamChartsMapper.toPeak30d
import com.dealhunter.app.core.network.mapper.SteamChartsMapper.toPeakAllTime
import com.dealhunter.app.core.network.service.SteamChartsApiService
import com.dealhunter.app.core.network.service.SteamCurrentPlayersApiService
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException

@Singleton
class SteamPlayersRepositoryImpl
    @Inject
    constructor(
        private val officialApi: SteamCurrentPlayersApiService,
        private val chartsApi: SteamChartsApiService,
    ) : SteamPlayersRepository {
        private companion object {
            const val NOW_TTL_MS = 15L * 60 * 1_000
            const val PEAKS_TTL_MS = 6L * 60 * 60 * 1_000
            const val OK_RESULT = 1
            const val CACHE_MAX_SIZE = 100
        }

        private data class CachedNow(
            val playersNow: Int,
            val fetchedAt: Long,
        )

        private data class CachedPeaks(
            val peak24h: Int?,
            val peak30d: Int?,
            val peakAllTime: Int?,
            val fetchedAt: Long,
        )

        private val nowCache = LruCache<Int, CachedNow>(CACHE_MAX_SIZE)
        private val peaksCache = LruCache<Int, CachedPeaks>(CACHE_MAX_SIZE)
        private val mutex = Mutex()

        override suspend fun getStats(steamAppId: Int): SteamPlayerStats? {
            val playersNow = fetchPlayersNow(steamAppId) ?: return null
            if (playersNow <= 0) return null
            val peaks = fetchPeaks(steamAppId)
            return SteamPlayerStats(
                playersNow = playersNow,
                peak24h = peaks?.peak24h,
                peak30d = peaks?.peak30d,
                peakAllTime = peaks?.peakAllTime,
            )
        }

        private suspend fun fetchPlayersNow(steamAppId: Int): Int? {
            nowCache.get(steamAppId)?.let { cached ->
                if (System.currentTimeMillis() - cached.fetchedAt < NOW_TTL_MS) {
                    return cached.playersNow
                }
            }
            return mutex.withLock {
                nowCache.get(steamAppId)?.let { cached ->
                    if (System.currentTimeMillis() - cached.fetchedAt < NOW_TTL_MS) {
                        return@withLock cached.playersNow
                    }
                }
                try {
                    val dto = officialApi.getCurrentPlayers(steamAppId).response
                    if (dto.result != OK_RESULT) {
                        return@withLock null
                    }
                    val count = dto.playerCount
                    nowCache.put(steamAppId, CachedNow(count, System.currentTimeMillis()))
                    count
                } catch (e: HttpException) {
                    Timber.w(e, "Steam current players failed for appId=%d (HTTP)", steamAppId)
                    null
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Timber.w(e, "Steam current players failed for appId=%d", steamAppId)
                    null
                }
            }
        }

        private suspend fun fetchPeaks(steamAppId: Int): CachedPeaks? {
            peaksCache.get(steamAppId)?.let { cached ->
                if (System.currentTimeMillis() - cached.fetchedAt < PEAKS_TTL_MS) {
                    return cached
                }
            }
            return mutex.withLock {
                peaksCache.get(steamAppId)?.let { cached ->
                    if (System.currentTimeMillis() - cached.fetchedAt < PEAKS_TTL_MS) {
                        return@withLock cached
                    }
                }
                try {
                    val series = chartsApi.getChartData(steamAppId)
                    val peaks =
                        CachedPeaks(
                            peak24h = series.toPeak24h(),
                            peak30d = series.toPeak30d(),
                            peakAllTime = series.toPeakAllTime(),
                            fetchedAt = System.currentTimeMillis(),
                        )
                    peaksCache.put(steamAppId, peaks)
                    peaks
                } catch (e: HttpException) {
                    Timber.w(e, "Steam charts peaks failed for appId=%d (HTTP)", steamAppId)
                    null
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Timber.w(e, "Steam charts peaks failed for appId=%d", steamAppId)
                    null
                }
            }
        }
    }
