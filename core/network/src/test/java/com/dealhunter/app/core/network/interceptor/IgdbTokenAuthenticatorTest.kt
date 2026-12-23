package com.dealhunter.app.core.network.interceptor

import com.dealhunter.app.core.network.ApiKeyProvider
import com.dealhunter.app.core.network.service.TwitchOAuthApiService
import com.dealhunter.app.core.network.service.TwitchTokenResponse
import dagger.Lazy
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.delay
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class IgdbTokenAuthenticatorTest {
    @Volatile private var tokenSalvo: String? = "velho"

    private val provider =
        mockk<ApiKeyProvider>().also { p ->
            every { p.getIgdbClientIdSync() } returns "cid"
            every { p.getIgdbClientSecretSync() } returns "segredo"
            every { p.getIgdbTokenSync() } answers { tokenSalvo }
            coEvery { p.setIgdbToken(any()) } answers { tokenSalvo = firstArg() }
        }
    private val twitch = mockk<TwitchOAuthApiService>()
    private val auth = IgdbTokenAuthenticator(provider, Lazy { twitch })

    private fun resposta401(token: String): Response {
        val req =
            Request
                .Builder()
                .url("https://api.igdb.com/v4/games")
                .header("Authorization", "Bearer $token")
                .build()
        return Response
            .Builder()
            .request(req)
            .protocol(Protocol.HTTP_1_1)
            .code(401)
            .message("Unauthorized")
            .body("".toResponseBody())
            .build()
    }

    @Test
    fun `duas requisicoes simultaneas com token vencido terminam as duas com o token novo`() {
        coEvery { twitch.fetchToken(any(), any(), any()) } coAnswers {
            delay(400)
            TwitchTokenResponse(accessToken = "novo", expiresIn = 5_000_000L)
        }
        val pool = Executors.newFixedThreadPool(2)
        val largada = CountDownLatch(1)
        val tarefas =
            List(2) {
                pool.submit<Request?> {
                    largada.await()
                    auth.authenticate(null, resposta401("velho"))
                }
            }
        largada.countDown()
        val resultados = tarefas.map { it.get(10, TimeUnit.SECONDS) }
        pool.shutdown()

        resultados.forEach { assertEquals("Bearer novo", it?.header("Authorization")) }
        coVerify(exactly = 1) { twitch.fetchToken(any(), any(), any()) }
    }

    @Test
    fun `token ja renovado por outra requisicao e reaproveitado sem nova chamada`() {
        tokenSalvo = "novo"

        val r = auth.authenticate(null, resposta401("velho"))

        assertEquals("Bearer novo", r?.header("Authorization"))
        coVerify(exactly = 0) { twitch.fetchToken(any(), any(), any()) }
    }

    @Test
    fun `sem client secret nao tenta renovar`() {
        every { provider.getIgdbClientSecretSync() } returns null

        assertNull(auth.authenticate(null, resposta401("velho")))
    }
}
