package com.dealhunter.app.core.network.service

import com.dealhunter.app.core.domain.util.suspendRunCatching
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import timber.log.Timber
import kotlin.coroutines.cancellation.CancellationException
import kotlin.coroutines.resume

/**
 * Descobre dinamicamente o path do endpoint de busca do HowLongToBeat lendo o
 * bundle JS do próprio site. O HLTB rotaciona o path (`api/find/`, `api/s/`,
 * `api/seek/`, etc.) com frequência; parsear o JS é a única forma resiliente de
 * acompanhar essas mudanças sem releases do app.
 *
 * Limites para a descoberta nunca virar um problema: no máximo [MAX_CHUNKS] arquivos JS, [MAX_BYTES]
 * lidos de cada resposta e [DISCOVERY_TIMEOUT_MS] no total (a chamada em andamento é cancelada).
 *
 * Fallback: `api/s/` — valor atual da lib Python de referência (howlongtobeatpy). O fallback
 * **vindo de falha não é guardado como definitivo**: a próxima descoberta só acontece depois de
 * [FAILURE_BACKOFF_MS], para não martelar o site, mas o caminho certo ainda pode ser achado depois.
 * Invalidar com [invalidate] em resposta 403/404 para forçar redescoberta.
 */
class HltbEndpointResolver internal constructor(
    private val client: OkHttpClient,
    private val nowMs: () -> Long,
) {
    constructor(client: OkHttpClient) : this(client, System::currentTimeMillis)

    companion object {
        private const val BASE_URL = "https://howlongtobeat.com/"
        internal const val FALLBACK_PATH = "api/s/"
        internal const val MAX_CHUNKS = 30
        internal const val MAX_BYTES = 2L * 1024 * 1024
        internal const val DISCOVERY_TIMEOUT_MS = 10_000L
        internal const val FAILURE_BACKOFF_MS = 5L * 60 * 1000

        // Regex que captura o path dentro de fetch("...", {method:"POST"}) no JS do HLTB.
        // O HLTB usa Next.js; o fetch está em um dos chunks estáticos.
        private val FETCH_PATH_REGEX =
            Regex("""fetch\(['"]([^'"]*api/[a-z0-9/._-]+)['"]\s*,\s*\{""")

        // Tags <script src="/_next/static/chunks/...js"> no HTML do homepage.
        private val SCRIPT_SRC_REGEX =
            Regex("""src="(/_next/static/chunks/[^"]+\.js)"""")
    }

    @Volatile private var cachedPath: String? = null

    @Volatile private var failedAt: Long = NEVER
    private val mutex = Mutex()

    suspend fun resolve(): String = cachedPath ?: mutex.withLock {
        cachedPath ?: run {
            val inBackoff = failedAt != NEVER && nowMs() - failedAt < FAILURE_BACKOFF_MS
            if (inBackoff) return@run FALLBACK_PATH
            val found = withTimeoutOrNull(DISCOVERY_TIMEOUT_MS) { discoverPath() }
            if (found != null) {
                cachedPath = found
                failedAt = NEVER
                found
            } else {
                Timber.d("HLTB: usando endpoint fallback = %s (sem guardar)", FALLBACK_PATH)
                failedAt = nowMs()
                FALLBACK_PATH
            }
        }
    }

    fun invalidate() {
        cachedPath = null
        failedAt = NEVER
    }

    /** Path descoberto, ou `null` se o site não respondeu ou não tem o path nos chunks lidos. */
    private suspend fun discoverPath(): String? = withContext(Dispatchers.IO) {
        try {
            val homeHtml = fetchBlocking(BASE_URL) ?: return@withContext null

            val chunkUrls =
                SCRIPT_SRC_REGEX
                    .findAll(homeHtml)
                    .map { BASE_URL.trimEnd('/') + it.groupValues[1] }
                    .take(MAX_CHUNKS)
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
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(e, "HLTB: falha na descoberta do endpoint, usando fallback")
        }
        null
    }

    /** Lê no máximo [MAX_BYTES] da resposta; cancelar a coroutine cancela a chamada de rede. */
    private suspend fun fetchBlocking(url: String): String? = suspendCancellableCoroutine { cont ->
        val call = client.newCall(
            Request
                .Builder()
                .url(url)
                .get()
                .build(),
        )
        cont.invokeOnCancellation { call.cancel() }
        val text =
            suspendRunCatching {
                call.execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val source = resp.body?.source() ?: return@use null
                    source.request(MAX_BYTES)
                    source.buffer.readUtf8(minOf(source.buffer.size, MAX_BYTES))
                }
            }.getOrNull()
        if (cont.isActive) cont.resume(text)
    }
}

private const val NEVER = Long.MIN_VALUE
