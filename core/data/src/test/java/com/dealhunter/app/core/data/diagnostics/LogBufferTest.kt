package com.dealhunter.app.core.data.diagnostics

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import timber.log.Timber
import java.time.OffsetDateTime
import java.time.ZoneOffset

class LogBufferTest {
    @Before
    fun setUp() = LogBuffer.clear()

    @After
    fun tearDown() {
        LogBuffer.clear()
        Timber.uprootAll()
    }

    @Test
    fun `guarda no maximo a capacidade e descarta o mais antigo`() {
        repeat(LogBuffer.CAPACITY + 5) { LogBuffer.add("linha $it") }

        val s = LogBuffer.snapshot()

        assertEquals(LogBuffer.CAPACITY, s.size)
        assertEquals("linha 5", s.first())
        assertEquals("linha ${LogBuffer.CAPACITY + 4}", s.last())
    }

    @Test
    fun `registra horario com fuso, nivel e tag`() {
        val agora = OffsetDateTime.of(2026, 12, 23, 10, 30, 0, 0, ZoneOffset.ofHours(-3))

        LogBuffer.record(6, "ItadApi", "falhou", RuntimeException("boom"), agora)

        val linha = LogBuffer.snapshot().single()
        assertTrue(linha, linha.startsWith("2026-12-23T10:30:00-03:00 E/ItadApi: falhou"))
        assertTrue(linha, linha.contains("RuntimeException: boom"))
    }

    @Test
    fun `chaves de api nunca entram no buffer`() {
        val segredos =
            listOf(
                "GET https://api.isthereanydeal.com/games/prices/v3?key=abc123SEGREDO&country=BR",
                "header Authorization: Bearer eyJhbGciOi.payload.assinatura",
                "apiKey=SEGREDO123 falhou",
                "client_secret: topsecret42",
                """{"access_token":"tok_123456","x":1}""",
                "senha password=hunter2 errada",
            )

        segredos.forEach { LogBuffer.record(5, "T", it, null) }

        val tudo = LogBuffer.snapshot().joinToString("\n")
        for (valor in listOf("abc123SEGREDO", "eyJhbGciOi", "SEGREDO123", "topsecret42", "tok_123456", "hunter2")) {
            assertFalse("vazou $valor em: $tudo", tudo.contains(valor))
        }
        assertTrue(tudo.contains("country=BR"))
    }

    @Test
    fun `ids de jogo em uuid continuam legiveis`() {
        val uuid = "018d937f-5d3a-7a0b-9c1e-2b4f6a8d0e13"

        LogBuffer.record(5, "T", "jogo $uuid sem preço", null)

        assertTrue(LogBuffer.snapshot().single().contains(uuid))
    }

    @Test
    fun `linha muito longa e cortada e quebras de linha viram espaco`() {
        LogBuffer.record(5, "T", "a\nb" + "x".repeat(5_000), null)

        val linha = LogBuffer.snapshot().single()
        assertEquals(LogBuffer.MAX_LINE_CHARS, linha.length)
        assertFalse(linha.contains('\n'))
    }

    @Test
    fun `a arvore so registra aviso e erro`() {
        Timber.plant(LogBuffer.Tree())

        Timber.d("detalhe")
        Timber.i("informacao")
        Timber.w("aviso")
        Timber.e(IllegalStateException("x"), "erro")

        val s = LogBuffer.snapshot()
        assertEquals(2, s.size)
        assertTrue(s[0].contains(" W/") && s[0].endsWith("aviso"))
        assertTrue(s[1].contains(" E/") && s[1].contains("IllegalStateException: x"))
    }
}
