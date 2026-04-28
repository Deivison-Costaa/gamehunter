package com.dealhunter.app.core.data.repository

import com.dealhunter.app.core.network.dto.twitch.TwitchGameDto
import com.dealhunter.app.core.network.dto.twitch.TwitchGamesResponseDto
import com.dealhunter.app.core.network.dto.twitch.TwitchStreamDto
import com.dealhunter.app.core.network.dto.twitch.TwitchStreamsResponseDto
import com.dealhunter.app.core.network.service.TwitchHelixApiService
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class TwitchRepositoryImplTest {
    private val service = mockk<TwitchHelixApiService>()
    private val repo = TwitchRepositoryImpl(service)

    private fun http(code: Int): HttpException {
        val body: ResponseBody = "boom".toResponseBody("text/plain".toMediaType())
        return HttpException(Response.error<Any>(code, body))
    }

    private fun gamesResponse(vararg games: Pair<String, String>): TwitchGamesResponseDto {
        val list = games.map { (id, name) -> TwitchGameDto(id = id, name = name) }
        return TwitchGamesResponseDto(list)
    }

    private fun streamsResponse(vararg viewers: Int): TwitchStreamsResponseDto {
        val streams =
            viewers.mapIndexed { i, v ->
                TwitchStreamDto(id = "s$i", userName = "u$i", viewerCount = v, gameName = "Hades")
            }
        return TwitchStreamsResponseDto(streams)
    }

    @Test
    fun `resolves game id then aggregates streams summary`() = runTest {
        coEvery { service.getGames("Hades") } returns gamesResponse("510218" to "Hades")
        coEvery { service.getStreams("510218", 100) } returns streamsResponse(500, 250, 50)

        val summary = repo.getStreamsSummary("Hades")

        assertNotNull(summary)
        assertEquals(3, summary!!.streamCount)
        assertEquals(800, summary.totalViewers)
        assertEquals("Hades", summary.gameName)
    }

    @Test
    fun `returns null when title is blank`() = runTest {
        val summary = repo.getStreamsSummary("   ")
        assertNull(summary)
    }

    @Test
    fun `returns null when game lookup yields no match`() = runTest {
        coEvery { service.getGames("Obscuro") } returns TwitchGamesResponseDto(emptyList())

        val summary = repo.getStreamsSummary("Obscuro")

        assertNull(summary)
        coVerify(exactly = 0) { service.getStreams(any(), any()) }
    }

    @Test
    fun `returns null when game found but no live streams`() = runTest {
        coEvery { service.getGames("Hades") } returns gamesResponse("510218" to "Hades")
        coEvery { service.getStreams("510218", 100) } returns TwitchStreamsResponseDto(emptyList())

        val summary = repo.getStreamsSummary("Hades")

        assertNull(summary)
    }

    @Test
    fun `cache hit fresh skips both network calls on second invocation`() = runTest {
        coEvery { service.getGames("Hades") } returns gamesResponse("510218" to "Hades")
        coEvery { service.getStreams("510218", 100) } returns streamsResponse(100)

        repo.getStreamsSummary("Hades")
        val second = repo.getStreamsSummary("Hades")

        assertNotNull(second)
        coVerify(exactly = 1) { service.getGames("Hades") }
        coVerify(exactly = 1) { service.getStreams("510218", 100) }
    }

    @Test
    fun `404 on streams returns null and does not cache`() = runTest {
        coEvery { service.getGames("Hades") } returns gamesResponse("510218" to "Hades")
        coEvery { service.getStreams("510218", 100) } throws http(404)

        val first = repo.getStreamsSummary("Hades")
        val second = repo.getStreamsSummary("Hades")

        assertNull(first)
        assertNull(second)
        // Game id is cached; only streams call retries.
        coVerify(exactly = 1) { service.getGames("Hades") }
        coVerify(exactly = 2) { service.getStreams("510218", 100) }
    }

    @Test
    fun `401 on games lookup returns null gracefully (auth missing)`() = runTest {
        coEvery { service.getGames("Hades") } throws http(401)

        val summary = repo.getStreamsSummary("Hades")

        assertNull(summary)
        coVerify(exactly = 0) { service.getStreams(any(), any()) }
    }

    @Test
    fun `network exception on streams returns null gracefully`() = runTest {
        coEvery { service.getGames("Hades") } returns gamesResponse("510218" to "Hades")
        coEvery { service.getStreams("510218", 100) } throws RuntimeException("offline")

        val summary = repo.getStreamsSummary("Hades")

        assertNull(summary)
    }

    @Test
    fun `case-insensitive title hits same cache entry`() = runTest {
        coEvery { service.getGames("Hades") } returns gamesResponse("510218" to "Hades")
        coEvery { service.getStreams("510218", 100) } returns streamsResponse(50)

        repo.getStreamsSummary("Hades")
        repo.getStreamsSummary("HADES")
        repo.getStreamsSummary("hades")

        // First lookup hit the network; subsequent same-key lookups are served from cache.
        coVerify(exactly = 1) { service.getGames("Hades") }
    }
}
