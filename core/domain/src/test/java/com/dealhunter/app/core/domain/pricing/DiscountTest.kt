package com.dealhunter.app.core.domain.pricing

import org.junit.Assert.assertEquals
import org.junit.Test

class DiscountTest {
    @Test
    fun `metade do preco e 50 por cento sem erro de ponto flutuante`() {
        assertEquals(50, discountPercent(49.99, 99.99))
        assertEquals(50, discountPercent(25.0, 50.0))
        assertEquals(50, discountPercent(0.5, 1.0))
    }

    @Test
    fun `trunca em vez de arredondar`() {
        // 25,00 de 49,99 é 49,99% de desconto: 49, nunca 50.
        assertEquals(49, discountPercent(25.0, 49.99))
        assertEquals(66, discountPercent(1.0, 3.0))
    }

    @Test
    fun `limites`() {
        assertEquals(0, discountPercent(100.0, 100.0))
        assertEquals(0, discountPercent(120.0, 100.0))
        assertEquals(100, discountPercent(0.0, 100.0))
        assertEquals(0, discountPercent(10.0, 0.0))
        assertEquals(0, discountPercent(10.0, -5.0))
        assertEquals(100, discountPercent(-1.0, 100.0))
    }

    @Test
    fun `valores como 1 - preco sobre regular que dariam 49 99999 no double`() {
        // (1 - 0.7 / 1.0) * 100 = 30.000000000000004 e (1 - 29.99 / 59.98) * 100 = 50.0 com ruído.
        assertEquals(30, discountPercent(0.7, 1.0))
        assertEquals(50, discountPercent(29.99, 59.98))
    }
}
