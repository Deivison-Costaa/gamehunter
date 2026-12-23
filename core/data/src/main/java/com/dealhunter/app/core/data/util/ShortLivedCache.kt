package com.dealhunter.app.core.data.util

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock

/**
 * Cache em memória de vida curta para respostas de rede repetidas na mesma abertura de tela
 * (ex.: `appdetails` da Steam, pedido por 6 caminhos diferentes ao abrir um jogo).
 *
 * - Respostas valem por [ttlMs]; falhas **nunca** são guardadas.
 * - Pedidos simultâneos da mesma chave compartilham uma só chamada de rede.
 * - Guarda no máximo [maxEntries] chaves (descarta a mais antiga).
 */
class ShortLivedCache<V : Any>(
    private val clock: Clock,
    private val ttlMs: Long,
    private val maxEntries: Int = 64,
) {
    private class Entry<V>(
        val value: V,
        val at: Long,
    )

    private val mutex = Mutex()
    private val entries = LinkedHashMap<String, Entry<V>>()
    private val inFlight = HashMap<String, CompletableDeferred<V>>()

    suspend fun get(
        key: String,
        loader: suspend () -> V,
    ): V {
        var isOwner = false
        var cached: V? = null
        val deferred =
            mutex.withLock {
                val hit = entries[key]
                if (hit != null && clock.millis() - hit.at < ttlMs) {
                    cached = hit.value
                    return@withLock null
                }
                inFlight[key] ?: CompletableDeferred<V>().also {
                    inFlight[key] = it
                    isOwner = true
                }
            }
        cached?.let { return it }
        checkNotNull(deferred)
        // Quem criou o Deferred carrega (fora do lock); os demais s� esperam por ele.
        return if (isOwner) load(key, deferred, loader) else deferred.await()
    }

    private suspend fun load(
        key: String,
        owner: CompletableDeferred<V>,
        loader: suspend () -> V,
    ): V = try {
        loader().also { value ->
            mutex.withLock {
                entries.remove(key)
                entries[key] = Entry(value, clock.millis())
                while (entries.size > maxEntries) entries.remove(entries.keys.first())
                inFlight.remove(key)
            }
            owner.complete(value)
        }
    } catch (e: CancellationException) {
        mutex.withLock { inFlight.remove(key) }
        owner.cancel(e)
        throw e
    } catch (e: Exception) {
        mutex.withLock { inFlight.remove(key) }
        owner.completeExceptionally(e)
        throw e
    }

    /** Esquece tudo (ex.: ao limpar o cache do app). */
    suspend fun clear() = mutex.withLock { entries.clear() }
}
