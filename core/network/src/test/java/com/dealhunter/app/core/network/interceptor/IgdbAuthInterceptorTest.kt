package com.dealhunter.app.core.network.interceptor

import com.dealhunter.app.core.network.ApiKeyProvider
import io.mockk.every
import io.mockk.mockk
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.IOException

class IgdbAuthInterceptorTest {
    private val requisicao = Request.Builder().url("https://api.igdb.com/v4/games").build()

    private fun provedor(
        clientId: String?,
        token: String?,
    ): ApiKeyProvider = mockk {
        every { getIgdbClientIdSync() } returns clientId
        every { getIgdbTokenSync() } returns token
    }

    /** Cadeia que devolve 200 e guarda a requisição que chegaria à rede. */
    private fun cadeia(enviada: MutableList<Request>): Interceptor.Chain = mockk {
        every { request() } returns requisicao
        every { proceed(any()) } answers {
            val req = firstArg<Request>()
            enviada += req
            Response
                .Builder()
                .request(req)
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .build()
        }
    }

    @Test
    fun `credenciais validas viram os headers Client-ID e Authorization`() {
        val enviada = mutableListOf<Request>()

        IgdbAuthInterceptor(provedor("meu-id", "meu-token")).intercept(cadeia(enviada))

        assertEquals("meu-id", enviada.single().header("Client-ID"))
        assertEquals("Bearer meu-token", enviada.single().header("Authorization"))
    }

    @Test
    fun `credencial com quebra de linha vira IOException e nao IllegalArgumentException`() {
        val enviada = mutableListOf<Request>()
        val interceptor = IgdbAuthInterceptor(provedor("meu-id\n", "meu-token"))

        assertThrows(IOException::class.java) { interceptor.intercept(cadeia(enviada)) }
        assertEquals(0, enviada.size)
    }

    @Test
    fun `credencial com caractere fora do ASCII vira IOException`() {
        val interceptor = IgdbAuthInterceptor(provedor("meu-id", "tokén"))

        assertThrows(IOException::class.java) { interceptor.intercept(cadeia(mutableListOf())) }
    }

    @Test
    fun `sem credenciais segue sem headers de autenticacao`() {
        val enviada = mutableListOf<Request>()

        IgdbAuthInterceptor(provedor(null, null)).intercept(cadeia(enviada))

        assertNull(enviada.single().header("Client-ID"))
        assertNull(enviada.single().header("Authorization"))
    }
}
