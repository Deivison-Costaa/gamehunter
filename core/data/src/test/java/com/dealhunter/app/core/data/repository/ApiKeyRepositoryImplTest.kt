package com.dealhunter.app.core.data.repository

import com.dealhunter.app.core.data.datastore.ApiKeyDataStore
import com.dealhunter.app.core.domain.model.KeyCheck
import com.dealhunter.app.core.network.service.GgDealsApiService
import com.dealhunter.app.core.network.service.ItadApiService
import com.dealhunter.app.core.network.service.TwitchHelixApiService
import com.dealhunter.app.core.network.service.TwitchOAuthApiService
import com.dealhunter.app.core.network.service.TwitchTokenResponse
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class ApiKeyRepositoryImplTest {
    private val dataStore = mockk<ApiKeyDataStore>(relaxed = true)
    private val twitch = mockk<TwitchHelixApiService>()
    private val itad = mockk<ItadApiService>()
    private val ggDeals = mockk<GgDealsApiService>()
    private val twitchOAuth = mockk<TwitchOAuthApiService>()
    private val repo = ApiKeyRepositoryImpl(dataStore, itad, ggDeals, twitch, twitchOAuth)

    private fun http(code: Int) = HttpException(Response.error<Any>(code, "".toResponseBody(null)))

    @Test
    fun `chave ITAD colada com espaco e quebra de linha e gravada limpa`() = runTest {
        repo.saveItadKey("  abc123\n")

        coVerify { dataStore.saveItadKey("abc123") }
    }

    @Test
    fun `chave GG deals e RAWG tambem sao normalizadas`() = runTest {
        repo.saveGgDealsKey("\u200Bgg-key ")
        repo.saveRawgKey(" rawg-key\n")

        coVerify { dataStore.saveGgDealsKey("gg-key") }
        coVerify { dataStore.saveRawgKey("rawg-key") }
    }

    @Test
    fun `credenciais IGDB com espaco nas pontas sao gravadas limpas`() = runTest {
        repo.saveIgdbCredentials(" client-id\n", "token-1 ")

        coVerify { dataStore.saveIgdbCredentials("client-id", "token-1") }
    }

    @Test
    fun `credencial IGDB com caractere invalido e recusada e nada e gravado`() = runTest {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repo.saveIgdbCredentials("client-id", "tokén") }
        }

        coVerify(exactly = 0) { dataStore.saveIgdbCredentials(any(), any()) }
    }

    @Test
    fun `validar credencial IGDB invalida devolve false sem tocar no armazenamento nem na rede`() = runTest {
        coEvery { twitch.getGames(any()) } throws AssertionError("não deveria chamar a rede")

        assertEquals(KeyCheck.INVALID, repo.validateIgdbCredentials("client-id", "tokén"))

        coVerify(exactly = 0) { dataStore.saveIgdbCredentials(any(), any()) }
    }

    @Test
    fun `testar chave ITAD envia a candidata na requisicao e nao toca no armazenamento`() = runTest {
        coEvery { itad.searchGames("a", 1, "candidata") } returns emptyList()

        assertEquals(KeyCheck.VALID, repo.validateItadKey("  candidata\n"))

        coVerify(exactly = 0) { dataStore.saveItadKey(any()) }
        coVerify(exactly = 0) { dataStore.clearItadKey() }
    }

    @Test
    fun `resposta 401 ou 403 da ITAD e chave invalida`() = runTest {
        coEvery { itad.searchGames(any(), any(), any()) } throws http(401)
        assertEquals(KeyCheck.INVALID, repo.validateItadKey("x"))

        coEvery { itad.searchGames(any(), any(), any()) } throws http(403)
        assertEquals(KeyCheck.INVALID, repo.validateItadKey("x"))
    }

    @Test
    fun `falha de rede ou erro do servico nao e chave invalida`() = runTest {
        coEvery { itad.searchGames(any(), any(), any()) } throws IOException("sem rede")
        assertEquals(KeyCheck.UNAVAILABLE, repo.validateItadKey("x"))

        coEvery { itad.searchGames(any(), any(), any()) } throws http(503)
        assertEquals(KeyCheck.UNAVAILABLE, repo.validateItadKey("x"))

        coVerify(exactly = 0) { dataStore.saveItadKey(any()) }
    }

    @Test
    fun `chave GG deals recusada e indisponivel sao distinguidas e nada e gravado`() = runTest {
        coEvery { ggDeals.getPricesBySteamAppId("730", "br", "k") } throws http(401)
        assertEquals(KeyCheck.INVALID, repo.validateGgDealsKey("k"))

        coEvery { ggDeals.getPricesBySteamAppId("730", "br", "k") } throws IOException()
        assertEquals(KeyCheck.UNAVAILABLE, repo.validateGgDealsKey("k"))

        coVerify(exactly = 0) { dataStore.saveGgDealsKey(any()) }
    }

    @Test
    fun `credenciais IGDB candidatas vao na requisicao sem passar pelo armazenamento`() = runTest {
        coEvery { twitch.getGames("Hades", "cid", "tok") } returns mockk(relaxed = true)

        assertEquals(KeyCheck.VALID, repo.validateIgdbCredentials("cid", "tok"))

        coVerify(exactly = 0) { dataStore.saveIgdbCredentials(any(), any()) }
    }

    @Test
    fun `client secret opcional e gravado limpo junto das credenciais`() = runTest {
        repo.saveIgdbCredentials("client-id", "token-1", " segredo\n")

        coVerify { dataStore.saveIgdbCredentials("client-id", "token-1", "segredo") }
    }

    @Test
    fun `gera token a partir do client id e do secret`() = runTest {
        coEvery { twitchOAuth.fetchToken("client-id", "segredo", any()) } returns TwitchTokenResponse(accessToken = "tok")

        assertEquals("tok", repo.generateIgdbToken(" client-id", "segredo\n"))
    }

    @Test
    fun `Twitch recusando ou sem rede nao gera token`() = runTest {
        coEvery { twitchOAuth.fetchToken(any(), any(), any()) } throws http(400)

        assertEquals(null, repo.generateIgdbToken("client-id", "errado"))
        assertEquals(null, repo.generateIgdbToken("", "segredo"))
    }
}
