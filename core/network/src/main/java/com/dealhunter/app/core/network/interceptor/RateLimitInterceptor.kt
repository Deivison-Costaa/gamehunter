package com.dealhunter.app.core.network.interceptor

import okhttp3.Interceptor
import okhttp3.Response
import timber.log.Timber
import javax.inject.Inject

/**
 * Retries on HTTP 429 with exponential backoff (1s → 2s → 4s).
 */
class RateLimitInterceptor
    @Inject
    constructor() : Interceptor {
        private companion object {
            const val MAX_RETRIES = 3
            const val BASE_DELAY_MS = 1_000L
        }

        override fun intercept(chain: Interceptor.Chain): Response {
            var response = chain.proceed(chain.request())
            var retryCount = 0

            while (response.code == 429 && retryCount < MAX_RETRIES) {
                val retryAfter = response.header("Retry-After")?.toLongOrNull()
                val delayMs =
                    if (retryAfter != null) {
                        retryAfter * 1_000L
                    } else {
                        BASE_DELAY_MS * (1L shl retryCount)
                    }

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
