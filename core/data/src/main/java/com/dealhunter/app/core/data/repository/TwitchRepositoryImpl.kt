package com.dealhunter.app.core.data.repository

import com.dealhunter.app.core.data.util.LruCache
import com.dealhunter.app.core.domain.model.TwitchStreamsSummary
import com.dealhunter.app.core.domain.repository.TwitchRepository
import com.dealhunter.app.core.network.mapper.TwitchHelixMapper.firstGame
import com.dealhunter.app.core.network.mapper.TwitchHelixMapper.toSummary
import com.dealhunter.app.core.network.service.TwitchHelixApiService
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException

/**
 * Resolve streams Twitch ao vivo em duas etapas: título do jogo → Twitch
 * game id (cache 24h, raramente muda) → lista de streams (cache 10min,
 * volátil). Mesmo OAuth token que IGDB usa, via `IgdbAuthInterceptor`
 * compartilhado.
 *
 * Falha graciosa: 401 (token expirado/ausente), 404, timeout ou exceção
 * → retorna `null`. Só serve cache stale como fallback se houver — nunca
 * inventa dado.
 */
@Singleton
class TwitchRepositoryImpl
    @Inject
    constructor(
        private val service: TwitchHelixApiService,
    ) : TwitchRepository {
        private companion object {
            const val GAME_ID_TTL_MS = 24L * 60 * 60 * 1_000
            const val STREAMS_TTL_MS = 10L * 60 * 1_000
            const val UNAUTHORIZED = 401
            const val NOT_FOUND = 404
            const val CACHE_MAX_SIZE = 100
        }

        private data class CachedGameId(
            val ref: GameRef?,
            val fetchedAt: Long,
        )

        private data class CachedSummary(
            val summary: TwitchStreamsSummary?,
            val fetchedAt: Long,
        )

        private data class GameRef(
            val twitchGameId: String,
            val twitchGameName: String,
        )

        private val gameIdCache = LruCache<String, CachedGameId>(CACHE_MAX_SIZE)
        private val streamsCache = LruCache<String, CachedSummary>(CACHE_MAX_SIZE)
        private val gameIdMutex = Mutex()
        private val streamsMutex = Mutex()

        override suspend fun getStreamsSummary(gameTitle: String): TwitchStreamsSummary? {
            val title = gameTitle.trim()
            if (title.isEmpty()) return null

            val gameRef = resolveGameId(title) ?: return null
            return resolveStreams(gameRef)
        }

        private suspend fun resolveGameId(title: String): GameRef? {
            val key = title.lowercase()
            gameIdCache.get(key)?.let { cached ->
                if (System.currentTimeMillis() - cached.fetchedAt < GAME_ID_TTL_MS) {
                    return cached.ref
                }
            }

            return gameIdMutex.withLock {
                gameIdCache.get(key)?.let { cached ->
                    if (System.currentTimeMillis() - cached.fetchedAt < GAME_ID_TTL_MS) {
                        return@withLock cached.ref
                    }
                }

                try {
                    val first = service.getGames(title).firstGame()
                    val ref = first?.let { GameRef(it.id, it.name) }
                    gameIdCache.put(key, CachedGameId(ref, System.currentTimeMillis()))
                    ref
                } catch (e: HttpException) {
                    if (e.code() == UNAUTHORIZED) {
                        Timber.w("Twitch /games returned 401 — auth missing/expired")
                    } else {
                        Timber.w(e, "Twitch /games lookup failed for title=%s (HTTP)", title)
                    }
                    gameIdCache.get(key)?.ref
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Timber.w(e, "Twitch /games lookup failed for title=%s", title)
                    gameIdCache.get(key)?.ref
                }
            }
        }

        private suspend fun resolveStreams(gameRef: GameRef): TwitchStreamsSummary? {
            val key = gameRef.twitchGameId
            streamsCache.get(key)?.let { cached ->
                if (System.currentTimeMillis() - cached.fetchedAt < STREAMS_TTL_MS) {
                    return cached.summary
                }
            }

            return streamsMutex.withLock {
                streamsCache.get(key)?.let { cached ->
                    if (System.currentTimeMillis() - cached.fetchedAt < STREAMS_TTL_MS) {
                        return@withLock cached.summary
                    }
                }

                try {
                    val summary = service.getStreams(key).toSummary(gameRef.twitchGameName)
                    streamsCache.put(key, CachedSummary(summary, System.currentTimeMillis()))
                    summary
                } catch (e: HttpException) {
                    if (e.code() == NOT_FOUND) {
                        // Sem registro pra esse game id: nada a cachear.
                        null
                    } else {
                        Timber.w(e, "Twitch /streams lookup failed for gameId=%s (HTTP)", key)
                        streamsCache.get(key)?.summary
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Timber.w(e, "Twitch /streams lookup failed for gameId=%s", key)
                    streamsCache.get(key)?.summary
                }
            }
        }
    }
