package com.dealhunter.app.core.network.service

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import timber.log.Timber

/**
 * Descobre dinamicamente o path do endpoint de busca do HowLongToBeat lendo o
 * bundle JS do próprio site. O HLTB rotaciona o path (`api/find/`, `api/s/`,
 * `api/seek/`, etc.) com frequência; parsear o JS é a única forma resiliente de
 * acompanhar essas mudanças sem releases do app.
 *
 * Fallback: `api/s/` — valor atual da lib Python de referência (howlongtobeatpy).
 * Invalidar com [invalidate] em resposta 403 para forçar redescoberta.
 */
class HltbEndpointResolver(private val client: OkHttpClient) {

    companion object {
        private const val BASE_URL = "https://howlongtobeat.com/"
        internal const val FALLBACK_PATH = "api/s/"

        // Regex que captura o path dentro de fetch("...", {method:"POST"}) no JS do HLTB.
        // O HLTB usa Next.js; o fetch está em um dos chunks estáticos.
        private val FETCH_PATH_REGEX =
            Regex("""fetch\(['"]([^'"]*api/[a-z0-9/._-]+)['"]\s*,\s*\{""")

        // Tags <script src="/_next/static/chunks/...js"> no HTML do homepage.
        private val SCRIPT_SRC_REGEX =
            Regex("""src="(/_next/static/chunks/[^"]+\.js)"""")
    }

    @Volatile private var cachedPath: String? = null
    private val mutex = Mutex()

    suspend fun resolve(): String =
        cachedPath ?: mutex.withLock {
            cachedPath ?: discoverPath().also { cachedPath = it }
        }

    fun invalidate() {
        cachedPath = null
    }

    private suspend fun discoverPath(): String =
        withContext(Dispatchers.IO) {
            try {
                val homeHtml = fetchBlocking(BASE_URL) ?: return@withContext FALLBACK_PATH

                val chunkUrls =
                    SCRIPT_SRC_REGEX
                        .findAll(homeHtml)
                        .map { BASE_URL.trimEnd('/') + it.groupValues[1] }
                        .toList()

                for (chunkUrl in chunkUrls) {
                    val js = fetchBlocking(chunkUrl) ?: continue
                    val match = FETCH_PATH_REGEX.find(js) ?: continue
                    val raw = match.groupValues[1]
                    val path =
                        raw.trimStart('/').let { if (it.endsWith('/')) it else "$it/" }
                    if (path.startsWith("api/")) {
                        Timber.d("HLTB: endpoint descoberto = %s", path)
                        return@withContext path
                    }
                }
            } catch (e: Exception) {
                Timber.w(e, "HLTB: falha na descoberta do endpoint, usando fallback")
            }
            Timber.d("HLTB: usando endpoint fallback = %s", FALLBACK_PATH)
            FALLBACK_PATH
        }

    private fun fetchBlocking(url: String): String? =
        runCatching {
            client
                .newCall(Request.Builder().url(url).get().build())
                .execute()
                .use { resp -> if (resp.isSuccessful) resp.body?.string() else null }
        }.getOrNull()
}
