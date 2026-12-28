package com.dealhunter.app.core.network.service

import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HltbEndpointResolverTest {
    private val home =
        """<html><script src="/_next/static/chunks/a.js"></script><script src="/_next/static/chunks/b.js"></script></html>"""
    private val jsComPath = """x=1;fetch("/api/find/",{method:"POST"})"""

    private class Cliente(
        val respostas: (String) -> Pair<Int, String>,
    ) {
        val urls = mutableListOf<String>()

        fun build(): OkHttpClient = OkHttpClient
            .Builder()
            .addInterceptor(
                Interceptor { chain ->
                    val url = chain.request().url.toString()
                    urls += url
                    val (codigo, corpo) = respostas(url)
                    Response
                        .Builder()
                        .request(chain.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(codigo)
                        .message("m")
                        .body(corpo.toResponseBody())
                        .build()
                },
            ).build()
    }

    @Test
    fun `descobre o path no chunk e guarda em cache`() = runBlocking {
        val c = Cliente { url -> if (url.endsWith("/")) 200 to home else 200 to jsComPath }
        val r = HltbEndpointResolver(c.build())

        assertEquals("api/find/", r.resolve())
        val chamadas = c.urls.size
        assertEquals("api/find/", r.resolve())
        assertEquals("segunda chamada vem do cache", chamadas, c.urls.size)
    }

    @Test
    fun `falha na descoberta cai no fallback sem guardar como definitivo`() = runBlocking {
        var agora = 0L
        var online = false
        val c =
            Cliente { url ->
                when {
                    !online -> 500 to ""
                    url.endsWith("/") -> 200 to home
                    else -> 200 to jsComPath
                }
            }
        val r = HltbEndpointResolver(c.build()) { agora }

        assertEquals(HltbEndpointResolver.FALLBACK_PATH, r.resolve())
        val chamadas = c.urls.size

        // Dentro da janela de espera não martela o site.
        online = true
        agora += 60_000
        assertEquals(HltbEndpointResolver.FALLBACK_PATH, r.resolve())
        assertEquals(chamadas, c.urls.size)

        // Passada a janela, tenta de novo e passa a usar o path certo.
        agora += HltbEndpointResolver.FAILURE_BACKOFF_MS
        assertEquals("api/find/", r.resolve())
    }

    @Test
    fun `invalidate forca nova descoberta imediatamente`() = runBlocking {
        var path = "/api/find/"
        val c = Cliente { url -> if (url.endsWith("/")) 200 to home else 200 to """fetch("$path",{""" }
        val r = HltbEndpointResolver(c.build())
        assertEquals("api/find/", r.resolve())

        path = "/api/seek/"
        r.invalidate()
        assertEquals("api/seek/", r.resolve())
    }

    @Test
    fun `le no maximo o limite de bytes de cada resposta`() = runBlocking {
        // O path só aparece depois do limite: não pode ser encontrado.
        val enorme = "a".repeat((HltbEndpointResolver.MAX_BYTES + 10_000).toInt()) + jsComPath
        val c = Cliente { url -> if (url.endsWith("/")) 200 to home else 200 to enorme }

        assertEquals(HltbEndpointResolver.FALLBACK_PATH, HltbEndpointResolver(c.build()).resolve())
    }

    @Test
    fun `limita a quantidade de chunks visitados`() = runBlocking {
        val muitos = (1..100).joinToString("") { """<script src="/_next/static/chunks/c$it.js"></script>""" }
        val c = Cliente { url -> if (url.endsWith("/")) 200 to muitos else 200 to "sem path" }

        assertEquals(HltbEndpointResolver.FALLBACK_PATH, HltbEndpointResolver(c.build()).resolve())
        assertTrue("visitou ${c.urls.size}", c.urls.size <= 1 + HltbEndpointResolver.MAX_CHUNKS)
    }
}
