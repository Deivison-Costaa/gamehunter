package com.dealhunter.app.core.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BrlInputParserTest {
    @Test
    fun `virgula e ponto como decimal`() {
        assertEquals(49.9, parseBrlAmount("49,90")!!, 0.0001)
        assertEquals(49.9, parseBrlAmount("49.90")!!, 0.0001)
        assertEquals(49.5, parseBrlAmount("49,5")!!, 0.0001)
        assertEquals(0.5, parseBrlAmount(",50")!!, 0.0001)
    }

    @Test
    fun `separador de milhar com decimal`() {
        assertEquals(1000.0, parseBrlAmount("1.000,00")!!, 0.0001)
        assertEquals(1000.0, parseBrlAmount("1,000.00")!!, 0.0001)
        assertEquals(1234567.89, parseBrlAmount("1.234.567,89")!!, 0.0001)
    }

    @Test
    fun `inteiros e milhar sem decimal`() {
        assertEquals(50.0, parseBrlAmount("50")!!, 0.0001)
        assertEquals(1000.0, parseBrlAmount("1.000")!!, 0.0001)
        assertEquals(1000000.0, parseBrlAmount("1.000.000")!!, 0.0001)
    }

    @Test
    fun `prefixo de moeda e espacos sao ignorados`() {
        assertEquals(49.9, parseBrlAmount("  R$ 49,90 ")!!, 0.0001)
    }

    @Test
    fun `entradas invalidas viram nulo`() {
        assertNull(parseBrlAmount(""))
        assertNull(parseBrlAmount("   "))
        assertNull(parseBrlAmount("abc"))
        assertNull(parseBrlAmount("4.9.9"))
        assertNull(parseBrlAmount("4,9999"))
        assertNull(parseBrlAmount("49,90,"))
        assertNull(parseBrlAmount("-5"))
    }

    @Test
    fun `zero nao e um preco valido`() {
        assertNull(parseBrlAmount("0"))
        assertNull(parseBrlAmount("0,00"))
    }
}
