package com.dealhunter.app.core.network.interceptor

import com.dealhunter.app.core.network.ApiKeyProvider
import com.dealhunter.app.core.network.CredentialOverride
import com.dealhunter.app.core.network.service.TwitchOAuthApiService
import dagger.Lazy
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import timber.log.Timber
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.locks.ReentrantLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Authenticator do OkHttp acionado quando IGDB/Twitch Helix retornam 401.
 * Tenta renovar o token via OAuth Client Credentials.
 *
 * Concorrência: só uma requisição renova o token por vez ([refreshLock]). As demais **esperam
 * até [WAIT_FOR_REFRESH_MS]** pelo resultado e repetem com o token novo, em vez de falhar com 401
 * (antes, trailers e o card do Twitch sumiam em rajadas logo após o token vencer). Se a espera
 * estourar, tentam com o token atual e, se for o mesmo que acabou de falhar, desistem.
 */
@Singleton
class IgdbTokenAuthenticator
    @Inject
    constructor(
        private val apiKeyProvider: ApiKeyProvider,
        private val twitchOAuthService: Lazy<TwitchOAuthApiService>,
    ) : Authenticator {
        private val refreshLock = ReentrantLock()
        private val lastRefreshAtMs = AtomicLong(0L)

        override fun authenticate(
            route: Route?,
            response: Response,
        ): Request? {
            // 401 ao testar credenciais candidatas é a resposta que se quer observar: não renova.
            if (response.request.header(CredentialOverride.CLIENT_ID) != null) return null
            if (responseCount(response) >= 2) {
                Timber.w("IgdbTokenAuthenticator: limite de retry atingido, abortando refresh")
                return null
            }

            val clientId = apiKeyProvider.getIgdbClientIdSync()
            val clientSecret = apiKeyProvider.getIgdbClientSecretSync()
            if (clientId == null || clientSecret == null) {
                Timber.w("IgdbTokenAuthenticator: credenciais OAuth ausentes — reconfigurar IGDB")
                return null
            }

            if (!refreshLock.tryLock(WAIT_FOR_REFRESH_MS, TimeUnit.MILLISECONDS)) {
                Timber.w("IgdbTokenAuthenticator: refresh demorou além da espera, retentando com token atual")
                return retryWithCurrentToken(response)
            }
            try {
                // Outra requisição pode ter renovado enquanto esta esperava o lock: basta repetir.
                val renewed = retryWithCurrentToken(response)
                if (renewed != null) return renewed
                if (System.currentTimeMillis() - lastRefreshAtMs.get() < REFRESH_THROTTLE_MS) {
                    Timber.w("IgdbTokenAuthenticator: refresh recente e o token continua recusado")
                    return null
                }

                val newToken =
                    runCatching {
                        runBlocking {
                            twitchOAuthService.get().fetchToken(clientId, clientSecret).accessToken
                        }
                    }.getOrElse {
                        Timber.e(it, "IgdbTokenAuthenticator: falha ao renovar token")
                        return null
                    }
                if (newToken.isBlank()) {
                    Timber.w("IgdbTokenAuthenticator: Twitch devolveu token vazio")
                    return null
                }

                runBlocking { apiKeyProvider.setIgdbToken(newToken) }
                lastRefreshAtMs.set(System.currentTimeMillis())
                Timber.i("IgdbTokenAuthenticator: token renovado com sucesso")

                return response.request
                    .newBuilder()
                    .header("Authorization", "Bearer $newToken")
                    .build()
            } finally {
                refreshLock.unlock()
            }
        }

        private fun retryWithCurrentToken(response: Response): Request? {
            val currentToken = apiKeyProvider.getIgdbTokenSync() ?: return null
            val authHeader = response.request.header("Authorization")
            return if (authHeader != "Bearer $currentToken") {
                response.request
                    .newBuilder()
                    .header("Authorization", "Bearer $currentToken")
                    .build()
            } else {
                null
            }
        }

        private fun responseCount(response: Response): Int {
            var count = 1
            var prior = response.priorResponse
            while (prior != null) {
                count++
                prior = prior.priorResponse
            }
            return count
        }

        private companion object {
            const val REFRESH_THROTTLE_MS = 60_000L
            const val WAIT_FOR_REFRESH_MS = 5_000L
        }
    }
