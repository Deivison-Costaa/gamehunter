package com.dealhunter.app.core.network.interceptor

import okhttp3.Interceptor
import okhttp3.Response
import timber.log.Timber
import javax.inject.Inject
import kotlin.random.Random

/**
 * Tenta de novo em HTTP 429, com backoff exponencial e jitter, mas dentro de um **orçamento de
 * espera** ([BUDGET_MS]) para não prender a thread do OkHttp (e a tela) por dezenas de segundos.
 *
 * - No máximo [MAX_RETRIES] novas tentativas, de 1 a 4 s cada.
 * - Se o `Retry-After` do servidor passar do orçamento restante, devolve o 429 na hora: esperar
 *   mais que isso só seguraria a requisição, e quem chamou já sabe tratar a falha.
 * - Se a chamada foi cancelada (usuário saiu da tela), para de esperar e devolve a resposta.
 */
class RateLimitInterceptor internal constructor(
    private val sleeper: (Long) -> Unit,
) : Interceptor {
    @Inject
    constructor() : this(Thread::sleep)

    companion object {
        const val MAX_RETRIES = 2
        const val BASE_DELAY_MS = 1_000L
        const val MAX_DELAY_MS = 4_000L
        const val BUDGET_MS = 8_000L
        const val JITTER_MS = 250L
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        var response = chain.proceed(chain.request())
        var retryCount = 0
        var waitedMs = 0L

        while (response.code == 429 && retryCount < MAX_RETRIES && !chain.call().isCanceled()) {
            val retryAfterMs = response.header("Retry-After")?.toLongOrNull()?.times(1_000L)
            val wantedMs = retryAfterMs ?: (BASE_DELAY_MS * (1L shl retryCount))
            // Retry-After acima do teto/orçamento: não vale esperar, devolve o 429 agora.
            if (wantedMs > MAX_DELAY_MS || waitedMs + wantedMs > BUDGET_MS) break
            // Jitter evita que vários PagingSources concorrentes tentem de novo no mesmo instante.
            val delayMs = wantedMs + Random.nextLong(JITTER_MS)

            Timber.w("Rate limited (429). Retry %d/%d in %dms", retryCount + 1, MAX_RETRIES, delayMs)
            response.close()

            try {
                sleeper(delayMs)
            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
                // A resposta anterior já foi fechada: refaz a requisição uma vez para devolver algo válido.
                return chain.proceed(chain.request())
            }
            waitedMs += delayMs

            if (chain.call().isCanceled()) return chain.proceed(chain.request())
            response = chain.proceed(chain.request())
            retryCount++
        }

        return response
    }
}
