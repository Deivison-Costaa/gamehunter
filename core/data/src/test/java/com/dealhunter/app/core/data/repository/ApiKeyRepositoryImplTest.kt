package com.dealhunter.app.core.data.repository

import com.dealhunter.app.core.data.datastore.ApiKeyDataStore
import com.dealhunter.app.core.network.service.GgDealsApiService
import com.dealhunter.app.core.network.service.ItadApiService
import com.dealhunter.app.core.network.service.TwitchHelixApiService
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

class ApiKeyRepositoryImplTest {
    private val dataStore = mockk<ApiKeyDataStore>(relaxed = true)
    private val twitch = mockk<TwitchHelixApiService>()
    private val repo = ApiKeyRepositoryImpl(dataStore, mockk<ItadApiService>(), mockk<GgDealsApiService>(), twitch)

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

        assertFalse(repo.validateIgdbCredentials("client-id", "tokén"))

        coVerify(exactly = 0) { dataStore.saveIgdbCredentials(any(), any()) }
    }
}
