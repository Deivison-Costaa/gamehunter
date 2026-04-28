package com.dealhunter.app.core.data.repository

import com.dealhunter.app.core.network.dto.steamplayers.CurrentPlayersDto
import com.dealhunter.app.core.network.dto.steamplayers.CurrentPlayersResponseDto
import com.dealhunter.app.core.network.service.SteamChartsApiService
import com.dealhunter.app.core.network.service.SteamCurrentPlayersApiService
import io.mockk.Called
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

class SteamPlayersRepositoryImplTest {
    private val officialApi = mockk<SteamCurrentPlayersApiService>()
    private val chartsApi = mockk<SteamChartsApiService>()
    private val repo = SteamPlayersRepositoryImpl(officialApi, chartsApi)

    private fun http(code: Int): HttpException {
        val body: ResponseBody = "boom".toResponseBody("text/plain".toMediaType())
        return HttpException(Response.error<Any>(code, body))
    }

    private fun okResponse(count: Int) = CurrentPlayersResponseDto(CurrentPlayersDto(playerCount = count, result = 1))

    private fun chartSeries(values: List<Int>): List<List<Double>> = values.mapIndexed { i, v -> listOf(i.toDouble(), v.toDouble()) }

    @Test
    fun `returns full stats when both APIs succeed`() = runTest {
        coEvery { officialApi.getCurrentPlayers(570) } returns okResponse(50_000)
        coEvery { chartsApi.getChartData(570) } returns chartSeries(listOf(10_000, 80_000, 25_000))

        val stats = repo.getStats(570)

        assertNotNull(stats)
        assertEquals(50_000, stats!!.playersNow)
        assertEquals(80_000, stats.peak24h)
        assertEquals(80_000, stats.peak30d)
    }

    @Test
    fun `returns playersNow only when steamcharts fails`() = runTest {
        coEvery { officialApi.getCurrentPlayers(730) } returns okResponse(900_000)
        coEvery { chartsApi.getChartData(730) } throws RuntimeException("offline")

        val stats = repo.getStats(730)

        assertNotNull(stats)
        assertEquals(900_000, stats!!.playersNow)
        assertNull(stats.peak24h)
        assertNull(stats.peak30d)
    }

    @Test
    fun `returns null when player_count is zero`() = runTest {
        coEvery { officialApi.getCurrentPlayers(99) } returns okResponse(0)

        val stats = repo.getStats(99)

        assertNull(stats)
        coVerify { chartsApi wasNot Called }
    }

    @Test
    fun `returns null when official API fails and skips steamcharts`() = runTest {
        coEvery { officialApi.getCurrentPlayers(404) } throws http(500)

        val stats = repo.getStats(404)

        assertNull(stats)
        coVerify { chartsApi wasNot Called }
    }

    @Test
    fun `returns null when official API result is not 1`() = runTest {
        coEvery { officialApi.getCurrentPlayers(13) } returns
            CurrentPlayersResponseDto(CurrentPlayersDto(playerCount = 999, result = 42))

        val stats = repo.getStats(13)

        assertNull(stats)
    }

    @Test
    fun `cache hit on second call skips both APIs`() = runTest {
        coEvery { officialApi.getCurrentPlayers(1145360) } returns okResponse(120)
        coEvery { chartsApi.getChartData(1145360) } returns chartSeries(listOf(150, 200, 100))

        repo.getStats(1145360)
        val second = repo.getStats(1145360)

        assertNotNull(second)
        assertEquals(120, second!!.playersNow)
        assertEquals(200, second.peak24h)
        coVerify(exactly = 1) { officialApi.getCurrentPlayers(1145360) }
        coVerify(exactly = 1) { chartsApi.getChartData(1145360) }
    }

    @Test
    fun `404 on official returns null without caching`() = runTest {
        coEvery { officialApi.getCurrentPlayers(7777) } throws http(404)

        assertNull(repo.getStats(7777))
        // No negative cache: second call hits the API again.
        coEvery { officialApi.getCurrentPlayers(7777) } returns okResponse(50)
        coEvery { chartsApi.getChartData(7777) } returns emptyList()
        val second = repo.getStats(7777)
        assertEquals(50, second?.playersNow)
        coVerify(exactly = 2) { officialApi.getCurrentPlayers(7777) }
    }
}
