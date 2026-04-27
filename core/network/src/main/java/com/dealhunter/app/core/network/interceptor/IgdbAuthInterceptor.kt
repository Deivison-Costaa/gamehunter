package com.dealhunter.app.core.network.interceptor

import com.dealhunter.app.core.network.ApiKeyProvider
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import timber.log.Timber
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Adds Client-ID and Authorization headers for IGDB API calls.
 * Tokens are stored in-memory; call [updateToken] to set/refresh them.
 */
@Singleton
class IgdbAuthInterceptor
    @Inject
    constructor(
        private val apiKeyProvider: ApiKeyProvider,
    ) : Interceptor {
        private val cachedToken = AtomicReference<String?>(null)

        fun updateToken(token: String) {
            cachedToken.set(token)
        }

        override fun intercept(chain: Interceptor.Chain): Response {
            val clientId = runBlocking { apiKeyProvider.getIgdbClientId() }
            val token = cachedToken.get() ?: runBlocking { apiKeyProvider.getIgdbToken() }

            if (clientId == null || token == null) {
                Timber.w("IgdbAuthInterceptor: missing credentials, skipping auth headers")
                return chain.proceed(chain.request())
            }

            val request =
                chain
                    .request()
                    .newBuilder()
                    .header("Client-ID", clientId)
                    .header("Authorization", "Bearer $token")
                    .build()

            val response = chain.proceed(request)

            if (response.code == 401) {
                Timber.w("IGDB returned 401 — token may be expired")
            }

            return response
        }
    }
