package com.dealhunter.app.core.network.interceptor

import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

/**
 * HLTB returns 403 for requests missing browser-like User-Agent and Referer
 * (validated via POC). Should only be attached to the HLTB-specific OkHttpClient.
 */
class HltbBrowserHeadersInterceptor
    @Inject
    constructor() : Interceptor {
        private companion object {
            const val USER_AGENT =
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                    "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
            const val REFERER = "https://howlongtobeat.com/"
        }

        override fun intercept(chain: Interceptor.Chain): Response {
            val request =
                chain
                    .request()
                    .newBuilder()
                    .header("User-Agent", USER_AGENT)
                    .header("Referer", REFERER)
                    .header("Accept", "*/*")
                    .build()
            return chain.proceed(request)
        }
    }
