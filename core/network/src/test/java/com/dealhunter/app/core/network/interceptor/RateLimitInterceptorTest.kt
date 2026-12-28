package com.dealhunter.app.core.network.interceptor

import io.mockk.every
import io.mockk.mockk
import okhttp3.Call
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RateLimitInterceptorTest {
    private val request = Request.Builder().url("https://api.exemplo.test/x").build()

    private fun resposta(
        codigo: Int,
        retryAfter: String? = null,
    ) = Response
        .Builder()
        .request(request)
        .protocol(Protocol.HTTP_1_1)
        .code(codigo)
        .message("m")
        .body("".toResponseBody())
        .apply { retryAfter?.let { header("Retry-After", it) } }
        .build()

    private class Execucao(
        val codigoFinal: Int,
        val chamadas: Int,
        val esperas: List<Long>,
    )

    private fun executa(
        codigos: List<Int>,
        retryAfter: String? = null,
        cancelada: Boolean = false,
    ): Execucao {
        val esperas = mutableListOf<Long>()
        var chamadas = 0
        val call = mockk<Call>()
        every { call.isCanceled() } returns cancelada
        val chain = mockk<Interceptor.Chain>()
        every { chain.request() } returns request
        every { chain.call() } returns call
        every { chain.proceed(any()) } answers {
            val codigo = codigos[minOf(chamadas, codigos.lastIndex)]
            chamadas++
            resposta(codigo, if (codigo == 429) retryAfter else null)
        }
        val resp = RateLimitInterceptor { esperas += it }.intercept(chain)
        return Execucao(resp.code, chamadas, esperas)
    }

    @Test
    fun `sem 429 nao espera nem repete`() {
        val r = executa(listOf(200))

        assertEquals(200, r.codigoFinal)
        assertEquals(1, r.chamadas)
        assertTrue(r.esperas.isEmpty())
    }

    @Test
    fun `Retry-After de 60 segundos devolve o 429 na hora sem esperar`() {
        val r = executa(listOf(429), retryAfter = "60")

        assertEquals(429, r.codigoFinal)
        assertEquals(1, r.chamadas)
        assertTrue("não pode dormir", r.esperas.isEmpty())
    }

    @Test
    fun `429 seguido de sucesso tenta de novo uma vez`() {
        val r = executa(listOf(429, 200))

        assertEquals(200, r.codigoFinal)
        assertEquals(2, r.chamadas)
        assertEquals(1, r.esperas.size)
        assertTrue(r.esperas[0] in 1_000L until 1_250L)
    }

    @Test
    fun `429 persistente para em duas tentativas e dentro do orcamento`() {
        val r = executa(listOf(429))

        assertEquals(429, r.codigoFinal)
        assertEquals(3, r.chamadas)
        assertEquals(2, r.esperas.size)
        assertTrue("espera total ${r.esperas.sum()}", r.esperas.sum() <= RateLimitInterceptor.BUDGET_MS)
    }

    @Test
    fun `Retry-After curto e respeitado`() {
        val r = executa(listOf(429, 200), retryAfter = "2")

        assertEquals(200, r.codigoFinal)
        assertTrue(r.esperas[0] in 2_000L until 2_250L)
    }

    @Test
    fun `chamada cancelada nao espera`() {
        val r = executa(listOf(429), cancelada = true)

        assertEquals(429, r.codigoFinal)
        assertEquals(1, r.chamadas)
        assertTrue(r.esperas.isEmpty())
    }
}
