package com.dealhunter.app.core.network.dto.steamplayers

import com.dealhunter.app.core.network.mapper.SteamChartsMapper.toPeak24h
import com.dealhunter.app.core.network.mapper.SteamChartsMapper.toPeak30d
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SteamPlayersDtoParseTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
        }

    private fun loadFixture(name: String): String {
        val stream =
            checkNotNull(javaClass.getResourceAsStream("/steamplayers/$name")) {
                "fixture /steamplayers/$name not on classpath"
            }
        return stream.bufferedReader().use { it.readText() }
    }

    @Test
    fun `parses ok response with player_count`() {
        val dto = json.decodeFromString(CurrentPlayersResponseDto.serializer(), loadFixture("current_players_ok.json"))
        assertEquals(12_345, dto.response.playerCount)
        assertEquals(1, dto.response.result)
    }

    @Test
    fun `parses zero player_count response`() {
        val dto = json.decodeFromString(CurrentPlayersResponseDto.serializer(), loadFixture("current_players_zero.json"))
        assertEquals(0, dto.response.playerCount)
        assertEquals(1, dto.response.result)
    }

    @Test
    fun `parses empty response object using defaults`() {
        val dto = json.decodeFromString(CurrentPlayersResponseDto.serializer(), loadFixture("current_players_empty.json"))
        assertEquals(0, dto.response.playerCount)
        assertEquals(0, dto.response.result)
    }

    @Test
    fun `peak24h returns max of last 24 entries`() {
        val series = (1..50).map { listOf(it.toDouble() * 1_000.0, it.toDouble() * 100.0) }
        // last 24 → entries 27..50, max players = 50 * 100 = 5000
        assertEquals(5_000, series.toPeak24h())
    }

    @Test
    fun `peak30d returns max of last 720 entries`() {
        val series = (1..1_000).map { listOf(it.toDouble(), it.toDouble() * 10.0) }
        // last 720 → entries 281..1000, max = 10000
        assertEquals(10_000, series.toPeak30d())
    }

    @Test
    fun `peaks fall back to whole list when shorter than window`() {
        val series = listOf(listOf(1.0, 100.0), listOf(2.0, 250.0), listOf(3.0, 180.0))
        assertEquals(250, series.toPeak24h())
        assertEquals(250, series.toPeak30d())
    }

    @Test
    fun `peaks return null on empty list`() {
        val series = emptyList<List<Double>>()
        assertNull(series.toPeak24h())
        assertNull(series.toPeak30d())
    }

    @Test
    fun `peaks return null when only zeros are in window`() {
        val series = listOf(listOf(1.0, 0.0), listOf(2.0, 0.0))
        assertNull(series.toPeak24h())
    }

    @Test
    fun `peaks ignore malformed entries without second slot`() {
        val series = listOf(listOf(1.0), listOf(2.0, 500.0), emptyList())
        assertEquals(500, series.toPeak24h())
    }
}
