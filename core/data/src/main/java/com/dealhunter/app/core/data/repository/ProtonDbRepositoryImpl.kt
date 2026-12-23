package com.dealhunter.app.core.data.repository

import com.dealhunter.app.core.data.util.LruCache
import com.dealhunter.app.core.domain.model.ProtonDbReport
import com.dealhunter.app.core.domain.repository.ProtonDbRepository
import com.dealhunter.app.core.network.mapper.ProtonDbMapper.toDomain
import com.dealhunter.app.core.network.service.ProtonDbApiService
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException

@Singleton
class ProtonDbRepositoryImpl
    @Inject
    constructor(
        private val service: ProtonDbApiService,
    ) : ProtonDbRepository {
        private companion object {
            const val CACHE_TTL_MS = 24L * 60 * 60 * 1_000
            const val NOT_FOUND = 404
            const val CACHE_MAX_SIZE = 100
        }

        private data class CachedReport(
            val report: ProtonDbReport,
            val fetchedAt: Long,
        )

        private val cache = LruCache<Int, CachedReport>(CACHE_MAX_SIZE)
        private val networkMutex = Mutex()

        override suspend fun getReport(steamAppId: Int): ProtonDbReport? {
            cache.get(steamAppId)?.let { cached ->
                if (System.currentTimeMillis() - cached.fetchedAt < CACHE_TTL_MS) {
                    return cached.report
                }
            }

            return networkMutex.withLock {
                cache.get(steamAppId)?.let { cached ->
                    if (System.currentTimeMillis() - cached.fetchedAt < CACHE_TTL_MS) {
                        return@withLock cached.report
                    }
                }

                try {
                    val report = service.getReport(steamAppId).toDomain() ?: return@withLock null
                    cache.put(steamAppId, CachedReport(report, System.currentTimeMillis()))
                    report
                } catch (e: HttpException) {
                    if (e.code() == NOT_FOUND) {
                        // ProtonDB has no record for this appid; nothing to cache.
                        null
                    } else {
                        Timber.w(e, "ProtonDB lookup failed for appId=%d (HTTP)", steamAppId)
                        cache.get(steamAppId)?.report
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Timber.w(e, "ProtonDB lookup failed for appId=%d", steamAppId)
                    cache.get(steamAppId)?.report
                }
            }
        }
    }
