package com.dealhunter.app.core.network.interceptor

import com.dealhunter.app.core.network.ApiKeyProvider
import com.dealhunter.app.core.network.CredentialOverride
import io.mockk.every
import io.mockk.mockk
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CredentialOverrideTest {
    private val provider = mockk<ApiKeyProvider>(relaxed = true) {
        every { getItadKeySync() } returns "salva"
        every { getGgDealsKeySync() } returns "salva"
        every { getIgdbClientIdSync() } returns "id-salvo"
        every { getIgdbTokenSync() } returns "token-salvo"
    }

    /** Executa o interceptor e devolve a requisição que seguiria para a rede. */
    private fun enviada(
        request: Request,
        interceptor: Interceptor,
    ): Request {
        var saida: Request? = null
        val chain = mockk<Interceptor.Chain>()
        every { chain.request() } returns request
        every { chain.proceed(any()) } answers {
            saida = firstArg()
            Response
                .Builder()
                .request(firstArg())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("ok")
                .build()
        }
        interceptor.intercept(chain)
        return checkNotNull(saida)
    }

    private fun request(vararg cabecalhos: Pair<String, String>) = Request
        .Builder()
        .url("https://exemplo.test/v1/x")
        .apply { cabecalhos.forEach { (k, v) -> header(k, v) } }
        .build()

    @Test
    fun `ITAD usa a chave salva quando nao ha override`() {
        val saida = enviada(request(), ApiKeyInterceptor(provider))

        assertEquals("salva", saida.url.queryParameter("key"))
    }

    @Test
    fun `ITAD usa a candidata do cabecalho e nao deixa o cabecalho sair`() {
        val saida = enviada(request(CredentialOverride.KEY to "candidata"), ApiKeyInterceptor(provider))

        assertEquals("candidata", saida.url.queryParameter("key"))
        assertNull(saida.header(CredentialOverride.KEY))
    }

    @Test
    fun `GG deals usa a candidata do cabecalho e nao deixa o cabecalho sair`() {
        val saida = enviada(request(CredentialOverride.KEY to "candidata"), GgDealsApiKeyInterceptor(provider))

        assertEquals("candidata", saida.url.queryParameter("key"))
        assertNull(saida.header(CredentialOverride.KEY))
    }

    @Test
    fun `IGDB usa as credenciais candidatas e remove os cabecalhos internos`() {
        val saida =
            enviada(
                request(CredentialOverride.CLIENT_ID to "id-novo", CredentialOverride.TOKEN to "token-novo"),
                IgdbAuthInterceptor(provider),
            )

        assertEquals("id-novo", saida.header("Client-ID"))
        assertEquals("Bearer token-novo", saida.header("Authorization"))
        assertNull(saida.header(CredentialOverride.CLIENT_ID))
        assertNull(saida.header(CredentialOverride.TOKEN))
    }

    @Test
    fun `IGDB sem override usa as credenciais salvas`() {
        val saida = enviada(request(), IgdbAuthInterceptor(provider))

        assertEquals("id-salvo", saida.header("Client-ID"))
        assertEquals("Bearer token-salvo", saida.header("Authorization"))
    }
}
