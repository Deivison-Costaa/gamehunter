package com.dealhunter.app.core.network.interceptor

import okhttp3.Interceptor
import okhttp3.Response
import timber.log.Timber
import javax.inject.Inject
import kotlin.random.Random

/**
 * Retries on HTTP 429 with exponential backoff + jitter. Clamps Retry-After
 * server hints at [MAX_DELAY_MS] para evitar bloquear a thread por longos períodos
 * caso o servidor envie um valor absurdo.
 */
class RateLimitInterceptor
    @Inject
    constructor() : Interceptor {
        private companion object {
            const val MAX_RETRIES = 3
            const val BASE_DELAY_MS = 1_000L
            const val MAX_DELAY_MS = 30_000L
            const val JITTER_MS = 500L
        }

        override fun intercept(chain: Interceptor.Chain): Response {
            var response = chain.proceed(chain.request())
            var retryCount = 0

            while (response.code == 429 && retryCount < MAX_RETRIES) {
                val retryAfterMs = response.header("Retry-After")?.toLongOrNull()?.times(1_000L)
                val baseDelay =
                    retryAfterMs ?: (BASE_DELAY_MS * (1L shl retryCount))
                // Clamp para evitar Retry-After absurdo (ex: 3600s) e adiciona jitter para evitar
                // thundering herd quando vários PagingSources concorrentes batem em 429 ao mesmo tempo.
                val clamped = baseDelay.coerceAtMost(MAX_DELAY_MS)
                val jitter = Random.nextLong(JITTER_MS)
                val delayMs = clamped + jitter

                Timber.w("Rate limited (429). Retry %d/%d in %dms", retryCount + 1, MAX_RETRIES, delayMs)
                response.close()

                try {
                    Thread.sleep(delayMs)
                } catch (e: InterruptedException) {
                    Thread.currentThread().interrupt()
                    break
                }

                response = chain.proceed(chain.request())
                retryCount++
            }

            return response
        }
    }
