package com.dealhunter.app.core.data.util

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class ShortLivedCacheTest {
    private class RelogioManual(
        var agora: Long = 0L,
    ) : Clock() {
        override fun getZone() = ZoneOffset.UTC

        override fun withZone(zone: java.time.ZoneId?) = this

        override fun instant(): Instant = Instant.ofEpochMilli(agora)
    }

    private val relogio = RelogioManual()
    private val cache = ShortLivedCache<String>(relogio, ttlMs = 1_000L, maxEntries = 2)

    @Test
    fun `segunda leitura dentro do TTL nao chama a rede`() = runTest {
        var chamadas = 0
        val carrega: suspend () -> String = { "v${++chamadas}" }

        assertEquals("v1", cache.get("a", carrega))
        relogio.agora = 999
        assertEquals("v1", cache.get("a", carrega))
        assertEquals(1, chamadas)
    }

    @Test
    fun `depois do TTL carrega de novo`() = runTest {
        var chamadas = 0
        val carrega: suspend () -> String = { "v${++chamadas}" }
        cache.get("a", carrega)

        relogio.agora = 1_000

        assertEquals("v2", cache.get("a", carrega))
    }

    @Test
    fun `pedidos simultaneos da mesma chave compartilham uma chamada`() = runTest {
        var chamadas = 0
        val carrega: suspend () -> String = {
            chamadas++
            delay(500)
            "ok"
        }

        val r = List(5) { async { cache.get("a", carrega) } }.awaitAll()

        assertEquals(List(5) { "ok" }, r)
        assertEquals(1, chamadas)
    }

    @Test
    fun `falha nao e guardada e a proxima tentativa recarrega`() = runTest {
        var chamadas = 0
        val instavel: suspend () -> String = {
            if (++chamadas == 1) throw IOException("sem rede") else "ok"
        }

        assertThrows(IOException::class.java) { kotlinx.coroutines.runBlocking { cache.get("a", instavel) } }
        assertEquals("ok", cache.get("a", instavel))
        assertEquals(2, chamadas)
    }

    @Test
    fun `descarta a entrada mais antiga acima do limite`() = runTest {
        var chamadas = 0
        val carrega: suspend () -> String = { "v${++chamadas}" }
        cache.get("a", carrega)
        cache.get("b", carrega)
        cache.get("c", carrega)

        cache.get("a", carrega)

        assertEquals("a foi descartada e recarregada", 4, chamadas)
    }
}
