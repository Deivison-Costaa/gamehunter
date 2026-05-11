package com.dealhunter.app.core.data.repository

import com.dealhunter.app.core.data.database.dao.HltbCacheDao
import com.dealhunter.app.core.data.database.entity.HltbCacheEntity
import com.dealhunter.app.core.domain.model.HltbTimes
import com.dealhunter.app.core.domain.repository.HltbRepository
import com.dealhunter.app.core.network.dto.hltb.HltbGameDto
import com.dealhunter.app.core.network.dto.hltb.HltbInitDto
import com.dealhunter.app.core.network.dto.hltb.HltbSearchResponseDto
import com.dealhunter.app.core.network.mapper.HltbMapper.toDomain
import com.dealhunter.app.core.network.service.HltbApiService
import com.dealhunter.app.core.network.service.buildHltbSearchBody
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max

@Singleton
class HltbRepositoryImpl
    @Inject
    constructor(
        private val service: HltbApiService,
        private val dao: HltbCacheDao,
    ) : HltbRepository {
        private companion object {
            const val CACHE_TTL_MS = 30L * 24 * 60 * 60 * 1_000 // 30 days
            const val MIN_CONFIDENCE = 0.8f
            const val FORBIDDEN = 403
        }

        private val sessionMutex = Mutex()

        @Volatile
        private var session: HltbInitDto? = null

        override suspend fun getTimes(query: String): HltbTimes? {
            val normalized = query.trim().lowercase()
            if (normalized.isEmpty()) return null

            dao.getByQuery(normalized)?.let { cached ->
                if (System.currentTimeMillis() - cached.fetchedAt < CACHE_TTL_MS) {
                    return cached.toDomain()
                }
            }

            return try {
                val match = searchAndMatch(query, normalized) ?: return null
                dao.upsert(match.toCacheEntity(normalized))
                match
            } catch (e: Exception) {
                Timber.w(e, "HLTB lookup failed for query=%s", query)
                // Stale cache is better than nothing — surface even if expired.
                dao.getByQuery(normalized)?.toDomain()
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
            // Reject matches with no useful data even if name matched.
            return best.toDomain(confidence).takeIf {
                it.mainHours != null || it.mainPlusHours != null || it.completionistHours != null
            }
        }

        private suspend fun searchWithRetry(query: String) = try {
            doSearch(query)
        } catch (e: HttpException) {
            if (e.code() == FORBIDDEN) {
                Timber.d("HLTB token expired, refreshing session and retrying")
                sessionMutex.withLock { session = null }
                doSearch(query)
            } else {
                throw e
            }
        }

        private suspend fun doSearch(query: String): HltbSearchResponseDto {
            // Snapshota a sessão uma única vez — evita que três chamadas independentes a
            // currentSession() obtenham instâncias diferentes em caso de race após invalidação.
            val s = currentSession()
            return service.search(
                token = s.token,
                hpKey = s.hpKey,
                hpVal = s.hpVal,
                body = buildHltbSearchBody(query = query, hpKey = s.hpKey, hpVal = s.hpVal),
            )
        }

        private suspend fun currentSession(): HltbInitDto = session ?: sessionMutex.withLock {
            session ?: service.init(System.currentTimeMillis()).also { session = it }
        }

        // ── Match scoring ─────────────────────────────────────────────────────
        // HLTB returns results ordered by popularity. Picking the first hit works
        // 9/9 in the POC, but we still verify name similarity to refuse confident-looking
        // wrong matches (e.g. nonsense queries that happen to surface a popular game).

        private fun pickBestMatch(
            normalizedQuery: String,
            candidates: List<HltbGameDto>,
        ): HltbGameDto? {
            // Honor HLTB's popularity ordering; only override if a later result is clearly closer.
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
