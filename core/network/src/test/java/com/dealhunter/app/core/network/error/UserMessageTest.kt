package com.dealhunter.app.core.network.error

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class UserMessageTest {
    private fun http(code: Int) = HttpException(Response.error<Any>(code, "x".toResponseBody("text/plain".toMediaType())))

    @Test
    fun `sem rede vira mensagem de conexao em portugues`() {
        val msg = UnknownHostException("Unable to resolve host \"api.isthereanydeal.com\"").toUserMessage()

        assertEquals("Sem conexão com a internet. Verifique a rede e tente de novo.", msg)
        assertFalse(msg.contains("Unable"))
    }

    @Test
    fun `timeout vira mensagem propria`() {
        assertEquals("A conexão demorou demais. Tente de novo.", SocketTimeoutException("timeout").toUserMessage())
    }

    @Test
    fun `IOException generica tambem e tratada como falta de conexao`() {
        assertEquals("Sem conexão com a internet. Verifique a rede e tente de novo.", IOException("boom").toUserMessage())
    }

    @Test
    fun `401 e 403 mandam revisar a chave`() {
        val esperado = "A chave de API foi recusada. Revise-a em Configurações."

        assertEquals(esperado, http(401).toUserMessage())
        assertEquals(esperado, http(403).toUserMessage())
    }

    @Test
    fun `429 pede para aguardar`() {
        assertEquals(
            "Muitas requisições em pouco tempo. Aguarde um instante e tente de novo.",
            http(429).toUserMessage(),
        )
    }

    @Test
    fun `5xx indica problema no servico`() {
        assertEquals("O serviço está com problemas no momento. Tente de novo mais tarde.", http(503).toUserMessage())
    }

    @Test
    fun `outros erros HTTP e excecoes desconhecidas usam a mensagem generica`() {
        val generica = "Não foi possível carregar os dados. Tente de novo."

        assertEquals(generica, http(404).toUserMessage())
        assertEquals(generica, IllegalStateException("x").toUserMessage())
    }

    @Test
    fun `a mensagem nunca expoe o texto tecnico da excecao`() {
        assertFalse(IllegalStateException("Cannot invoke method on null").toUserMessage().contains("null"))
    }
}
