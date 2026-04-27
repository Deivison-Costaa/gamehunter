package com.dealhunter.app.core.network.interceptor

import com.dealhunter.app.core.network.ApiKeyProvider
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

/**
 * Adds ?key=<itadKey> to all requests on the ITAD OkHttpClient.
 * Should only be attached to the ITAD-specific OkHttpClient.
 */
class ApiKeyInterceptor
    @Inject
    constructor(
        private val apiKeyProvider: ApiKeyProvider,
    ) : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            val key =
                runBlocking { apiKeyProvider.getItadKey() }
                    ?: return chain.proceed(chain.request())

            val request = chain.request()
            val url =
                request.url
                    .newBuilder()
                    .addQueryParameter("key", key)
                    .build()

            return chain.proceed(request.newBuilder().url(url).build())
        }
    }
