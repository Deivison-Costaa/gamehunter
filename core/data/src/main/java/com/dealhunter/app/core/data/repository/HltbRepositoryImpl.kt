package com.dealhunter.app.core.data.repository

import com.dealhunter.app.core.data.database.dao.HltbCacheDao
import com.dealhunter.app.core.data.database.entity.HltbCacheEntity
import com.dealhunter.app.core.domain.model.HltbTimes
import com.dealhunter.app.core.domain.repository.HltbLookupResult
import com.dealhunter.app.core.domain.repository.HltbRepository
import com.dealhunter.app.core.network.dto.hltb.HltbGameDto
import com.dealhunter.app.core.network.dto.hltb.HltbInitDto
import com.dealhunter.app.core.network.dto.hltb.HltbSearchResponseDto
import com.dealhunter.app.core.network.mapper.HltbMapper.toDomain
import com.dealhunter.app.core.network.service.HltbApiService
import com.dealhunter.app.core.network.service.HltbEndpointResolver
import com.dealhunter.app.core.network.service.buildHltbSearchBody
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.max

@Singleton
class HltbRepositoryImpl
    @Inject
    constructor(
        private val service: HltbApiService,
        private val dao: HltbCacheDao,
        private val resolver: HltbEndpointResolver,
    ) : HltbRepository {
        private companion object {
            const val CACHE_TTL_MS = 30L * 24 * 60 * 60 * 1_000
            const val MIN_CONFIDENCE = 0.8f
            const val FORBIDDEN = 403
            const val NOT_FOUND = 404
            const val BASE_URL = "https://howlongtobeat.com/"
        }

        private val sessionMutex = Mutex()

        @Volatile
        private var session: HltbInitDto? = null

        override suspend fun getTimes(query: String): HltbTimes? = when (val result = getTimesResult(query)) {
            is HltbLookupResult.Found -> result.times
            else -> null
        }

        override suspend fun getTimesResult(query: String): HltbLookupResult {
            val normalized = query.trim().lowercase()
            if (normalized.isEmpty()) return HltbLookupResult.NoMatch

            dao.getByQuery(normalized)?.let { cached ->
                if (System.currentTimeMillis() - cached.fetchedAt < CACHE_TTL_MS) {
                    return HltbLookupResult.Found(cached.toDomain())
                }
            }

            return try {
                val match = searchAndMatch(query, normalized)
                    ?: return HltbLookupResult.NoMatch
                dao.upsert(match.toCacheEntity(normalized))
                HltbLookupResult.Found(match)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.w(e, "HLTB lookup failed for query=%s", query)
                // Cache expirado ainda é melhor que nada
                dao.getByQuery(normalized)?.let { return HltbLookupResult.Found(it.toDomain()) }
                HltbLookupResult.Error
            }
        }

        private suspend fun searchAndMatch(
            originalQuery: String,
            normalized: String,
        ): HltbTimes? {
            val candidates = searchWithRetry(originalQuery).data.takeIf { it.isNotEmpty() } ?: return null
            val best = pickBestMatch(normalized, candidates) ?: return null
            val confidence = similarity(normalized, best.gameName.lowercase())
            if (confidence < MIN_CONFIDENCE) return null
            return best.toDomain(confidence).takeIf {
                it.mainHours != null || it.mainPlusHours != null || it.completionistHours != null
            }
        }

        private suspend fun searchWithRetry(query: String) = try {
            doSearch(query)
        } catch (e: HttpException) {
            if (e.code() == FORBIDDEN || e.code() == NOT_FOUND) {
                Timber.d("HLTB token/endpoint expirado, invalidando sessão e redescobindo endpoint")
                sessionMutex.withLock { session = null }
                resolver.invalidate()
                doSearch(query)
            } else {
                throw e
            }
        }

        private suspend fun doSearch(query: String): HltbSearchResponseDto {
            val s = currentSession()
            val path = resolver.resolve()
            return service.search(
                url = "$BASE_URL$path",
                token = s.token,
                hpKey = s.hpKey,
                hpVal = s.hpVal,
                body = buildHltbSearchBody(query = query, hpKey = s.hpKey, hpVal = s.hpVal),
            )
        }

        private suspend fun currentSession(): HltbInitDto = session ?: sessionMutex.withLock {
            session ?: run {
                val path = resolver.resolve()
                service
                    .init(
                        url = "${BASE_URL}${path}init",
                        timestamp = System.currentTimeMillis(),
                    ).also { session = it }
            }
        }

        // ── Match scoring ─────────────────────────────────────────────────────

        private fun pickBestMatch(
            normalizedQuery: String,
            candidates: List<HltbGameDto>,
        ): HltbGameDto? {
            val first = candidates.first()
            val firstScore = similarity(normalizedQuery, first.gameName.lowercase())
            val better =
                candidates
                    .drop(1)
                    .firstOrNull { c ->
                        similarity(normalizedQuery, c.gameName.lowercase()) > firstScore + 0.1f
                    }
            return better ?: first
        }

        private fun similarity(
            a: String,
            b: String,
        ): Float {
            if (a.isEmpty() || b.isEmpty()) return 0f
            val distance = levenshtein(a, b)
            val longest = max(a.length, b.length)
            return 1f - distance.toFloat() / longest
        }

        private fun levenshtein(
            a: String,
            b: String,
        ): Int {
            if (a == b) return 0
            if (a.isEmpty()) return b.length
            if (b.isEmpty()) return a.length

            var prev = IntArray(b.length + 1) { it }
            var curr = IntArray(b.length + 1)
            for (i in 1..a.length) {
                curr[0] = i
                for (j in 1..b.length) {
                    val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                    curr[j] =
                        minOf(
                            curr[j - 1] + 1,
                            prev[j] + 1,
                            prev[j - 1] + cost,
                        )
                }
                val tmp = prev
                prev = curr
                curr = tmp
            }
            return prev[b.length]
        }
    }

private fun HltbTimes.toCacheEntity(queryNorm: String) = HltbCacheEntity(
    queryNorm = queryNorm,
    matchedName = matchedName,
    releaseYear = releaseYear,
    mainHours = mainHours,
    mainPlusHours = mainPlusHours,
    completionistHours = completionistHours,
    confidence = confidence,
    fetchedAt = System.currentTimeMillis(),
)

private fun HltbCacheEntity.toDomain() = HltbTimes(
    matchedName = matchedName,
    releaseYear = releaseYear,
    mainHours = mainHours,
    mainPlusHours = mainPlusHours,
    completionistHours = completionistHours,
    confidence = confidence,
)
