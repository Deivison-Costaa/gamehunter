package com.dealhunter.app.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiCredentialsTest {
    @Test
    fun `sanitize remove espacos e quebras de linha das pontas e do meio`() {
        assertEquals("abc123", ApiCredentials.sanitize("  abc123\n"))
        assertEquals("abc123", ApiCredentials.sanitize("abc 123"))
        assertEquals("abc123", ApiCredentials.sanitize("\tabc\r\n123 "))
    }

    @Test
    fun `sanitize remove caracteres invisiveis colados junto com a chave`() {
        assertEquals("abc123", ApiCredentials.sanitize("\uFEFFabc\u200B123\u200D"))
        assertEquals("abc123", ApiCredentials.sanitize("\u00A0abc123\u00A0"))
    }

    @Test
    fun `sanitize preserva chaves validas`() {
        assertEquals("a1B2-c3_D4.e5", ApiCredentials.sanitize("a1B2-c3_D4.e5"))
    }

    @Test
    fun `isHeaderSafe aceita ASCII imprimivel sem espaco`() {
        assertTrue(ApiCredentials.isHeaderSafe("a1B2-c3_D4.e5~+/="))
    }

    @Test
    fun `isHeaderSafe recusa vazio, espaco, quebra de linha e fora do ASCII`() {
        assertFalse(ApiCredentials.isHeaderSafe(""))
        assertFalse(ApiCredentials.isHeaderSafe("abc 123"))
        assertFalse(ApiCredentials.isHeaderSafe("abc\n123"))
        assertFalse(ApiCredentials.isHeaderSafe("chavé"))
        assertFalse(ApiCredentials.isHeaderSafe("abc\u200B"))
    }
}
