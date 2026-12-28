package com.dealhunter.app.core.network.interceptor

import com.dealhunter.app.core.network.MatureContentPolicy
import io.mockk.every
import io.mockk.mockk
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SteamAgeGateInterceptorTest {
    private fun enviada(
        permitido: Boolean,
        cookieOriginal: String? = null,
    ): Request {
        var saida: Request? = null
        val chain = mockk<Interceptor.Chain>()
        val request =
            Request
                .Builder()
                .url("https://store.steampowered.com/app/292030")
                .apply { cookieOriginal?.let { header("Cookie", it) } }
                .build()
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
        SteamAgeGateInterceptor(MatureContentPolicy { permitido }).intercept(chain)
        return checkNotNull(saida)
    }

    @Test
    fun `com conteudo adulto permitido envia o cookie de bypass`() {
        val cookie = enviada(permitido = true).header("Cookie")

        assertEquals("birthtime=628502401; wants_mature_content=1", cookie)
    }

    @Test
    fun `com conteudo adulto bloqueado nao envia nenhum cookie`() {
        assertNull(enviada(permitido = false).header("Cookie"))
    }

    @Test
    fun `o padrao da politica preserva o comportamento anterior`() {
        assertEquals(true, MatureContentPolicy.AllowAll.isAllowed())
    }
}
