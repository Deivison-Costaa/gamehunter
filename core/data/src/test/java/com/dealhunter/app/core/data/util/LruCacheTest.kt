package com.dealhunter.app.core.data.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class LruCacheTest {
    @Test
    fun `get retorna null para chave ausente`() {
        val cache = LruCache<Int, String>(maxSize = 2)

        assertNull(cache.get(1))
    }

    @Test
    fun `put e get devolvem o valor gravado`() {
        val cache = LruCache<Int, String>(maxSize = 2)

        cache.put(1, "um")

        assertEquals("um", cache.get(1))
    }

    @Test
    fun `put sobre chave existente substitui o valor e devolve o anterior`() {
        val cache = LruCache<Int, String>(maxSize = 2)
        cache.put(1, "um")

        val anterior = cache.put(1, "uno")

        assertEquals("um", anterior)
        assertEquals("uno", cache.get(1))
    }

    @Test
    fun `ao passar da capacidade descarta o menos recentemente usado`() {
        val cache = LruCache<Int, String>(maxSize = 2)
        cache.put(1, "um")
        cache.put(2, "dois")

        cache.put(3, "tres")

        assertNull(cache.get(1))
        assertEquals("dois", cache.get(2))
        assertEquals("tres", cache.get(3))
    }

    @Test
    fun `get conta como uso e poupa a entrada do descarte`() {
        val cache = LruCache<Int, String>(maxSize = 2)
        cache.put(1, "um")
        cache.put(2, "dois")
        cache.get(1)

        cache.put(3, "tres")

        assertEquals("um", cache.get(1))
        assertNull(cache.get(2))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `capacidade zero ou negativa e rejeitada`() {
        LruCache<Int, String>(maxSize = 0)
    }

    @Test
    fun `acessos concorrentes nao quebram nem ultrapassam a capacidade`() {
        val capacidade = 50
        val cache = LruCache<Int, Int>(maxSize = capacidade)
        val pool = Executors.newFixedThreadPool(8)
        val erros = AtomicInteger(0)

        repeat(8) { t ->
            pool.execute {
                runCatching {
                    repeat(5_000) { i ->
                        cache.put((t * 5_000 + i) % 500, i)
                        cache.get(i % 500)
                    }
                }.onFailure { erros.incrementAndGet() }
            }
        }
        pool.shutdown()
        assertTrue(pool.awaitTermination(30, TimeUnit.SECONDS))

        assertEquals(0, erros.get())
        assertTrue(cache.size() <= capacidade)
    }
}
