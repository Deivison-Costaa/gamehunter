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
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Authenticator do OkHttp acionado quando IGDB/Twitch Helix retornam 401.
 * Tenta renovar o token via OAuth Client Credentials.
 *
 * Concorrência: usa [AtomicBoolean] para garantir que apenas um thread faça
 * o fetch de token por vez — outros retornam null imediatamente sem bloquear
 * (o caller vai retentar com o token renovado automaticamente pelo OkHttp).
 * Evita o bug anterior de `synchronized(this)` que bloqueava N threads do
 * dispatcher OkHttp por até 30 s em rajada de 401 paralelos.
 */
@Singleton
class IgdbTokenAuthenticator
    @Inject
    constructor(
        private val apiKeyProvider: ApiKeyProvider,
        private val twitchOAuthService: Lazy<TwitchOAuthApiService>,
    ) : Authenticator {
        private val isRefreshing = AtomicBoolean(false)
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

            val now = System.currentTimeMillis()
            if (now - lastRefreshAtMs.get() < REFRESH_THROTTLE_MS) {
                Timber.w("IgdbTokenAuthenticator: refresh recente, retentando com token atual")
                return retryWithCurrentToken(response)
            }

            // CAS: apenas 1 thread faz o refresh. Os outros retornam null sem bloquear —
            // OkHttp não retentará automaticamente com null, mas a próxima request regular
            // usará o token renovado gravado pelo thread vencedor.
            if (!isRefreshing.compareAndSet(false, true)) {
                Timber.d("IgdbTokenAuthenticator: refresh em andamento por outro thread")
                return retryWithCurrentToken(response)
            }

            return try {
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

                response.request
                    .newBuilder()
                    .header("Authorization", "Bearer $newToken")
                    .build()
            } finally {
                isRefreshing.set(false)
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
        }
    }
