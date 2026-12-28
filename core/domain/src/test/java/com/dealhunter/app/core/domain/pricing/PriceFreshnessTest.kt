package com.dealhunter.app.core.domain.pricing

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PriceFreshnessTest {
    private val agora = 1_000_000_000_000L
    private val hora = 60 * 60 * 1000L

    @Test
    fun `preco nunca consultado e desatualizado`() = assertTrue(isPriceStale(null, agora))

    @Test
    fun `preco de 23 horas atras ainda vale`() = assertFalse(isPriceStale(agora - 23 * hora, agora))

    @Test
    fun `no limite de 24 horas ainda vale e logo depois vence`() {
        assertFalse(isPriceStale(agora - 24 * hora, agora))
        assertTrue(isPriceStale(agora - 24 * hora - 1, agora))
    }
}
