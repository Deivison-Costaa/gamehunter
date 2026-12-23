package com.dealhunter.app.core.network.util

import org.junit.Assert.assertEquals
import org.junit.Test

class IsoInstantTest {
    private val meioDiaUtc = 1_777_629_600_000L // 2026-05-01T10:00:00Z

    @Test
    fun `instante com Z`() {
        assertEquals(meioDiaUtc, parseIsoInstantMillis("2026-05-01T10:00:00Z"))
    }

    @Test
    fun `instante com deslocamento e convertido para UTC`() {
        assertEquals(meioDiaUtc, parseIsoInstantMillis("2026-05-01T12:00:00+02:00"))
        assertEquals(meioDiaUtc, parseIsoInstantMillis("2026-05-01T07:00:00-03:00"))
    }

    @Test
    fun `instante com fracao de segundos`() {
        assertEquals(meioDiaUtc + 123, parseIsoInstantMillis("2026-05-01T10:00:00.123Z"))
    }

    @Test
    fun `data pura vira meia-noite UTC`() {
        assertEquals(1_777_593_600_000L, parseIsoInstantMillis("2026-05-01"))
    }

    @Test
    fun `nulo vazio e lixo viram zero`() {
        assertEquals(0L, parseIsoInstantMillis(null))
        assertEquals(0L, parseIsoInstantMillis(""))
        assertEquals(0L, parseIsoInstantMillis("   "))
        assertEquals(0L, parseIsoInstantMillis("ontem"))
    }
}
