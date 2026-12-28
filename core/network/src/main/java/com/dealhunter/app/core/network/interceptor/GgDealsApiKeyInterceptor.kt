package com.dealhunter.app.core.network.interceptor

import com.dealhunter.app.core.network.ApiKeyProvider
import com.dealhunter.app.core.network.CredentialOverride
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

/**
 * Adds ?key=<ggDealsKey> to all requests on the GG.deals OkHttpClient.
 * Should only be attached to the GG.deals-specific OkHttpClient.
 */
class GgDealsApiKeyInterceptor
    @Inject
    constructor(
        private val apiKeyProvider: ApiKeyProvider,
    ) : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            val request = chain.request()
            // Teste de chave candidata: usa o valor da requisição, sem tocar na chave salva.
            val override = request.header(CredentialOverride.KEY)
            val key = override ?: apiKeyProvider.getGgDealsKeySync() ?: return chain.proceed(request)
            val url =
                request.url
                    .newBuilder()
                    .addQueryParameter("key", key)
                    .build()

            return chain.proceed(
                request
                    .newBuilder()
                    .removeHeader(CredentialOverride.KEY)
                    .url(url)
                    .build(),
            )
        }
    }
