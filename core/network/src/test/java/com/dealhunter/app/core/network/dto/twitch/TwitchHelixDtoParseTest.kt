package com.dealhunter.app.core.network.dto.twitch

import com.dealhunter.app.core.network.mapper.TwitchHelixMapper.firstGame
import com.dealhunter.app.core.network.mapper.TwitchHelixMapper.toSummary
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TwitchHelixDtoParseTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
        }

    // ── /helix/games?name=X ───────────────────────────────────────────────────

    @Test
    fun `parses games response with single match`() {
        val raw =
            """
            {
              "data": [
                { "id": "510218", "name": "Hades", "box_art_url": "https://x" }
              ]
            }
            """.trimIndent()
        val dto = json.decodeFromString(TwitchGamesResponseDto.serializer(), raw)
        assertEquals(1, dto.games.size)
        assertEquals("510218", dto.games[0].id)
        assertEquals("Hades", dto.games[0].name)
        assertEquals("510218", dto.firstGame()?.id)
    }

    @Test
    fun `parses empty games response`() {
        val raw = """{ "data": [] }"""
        val dto = json.decodeFromString(TwitchGamesResponseDto.serializer(), raw)
        assertEquals(0, dto.games.size)
        assertNull(dto.firstGame())
    }

    @Test
    fun `firstGame skips entries with blank id`() {
        val dto =
            TwitchGamesResponseDto(
                games =
                    listOf(
                        TwitchGameDto(id = "", name = "Trash"),
                        TwitchGameDto(id = "42", name = "Real"),
                    ),
            )
        assertEquals("42", dto.firstGame()?.id)
    }

    // ── /helix/streams?game_id=X ─────────────────────────────────────────────

    @Test
    fun `toSummary returns null when streams list is empty`() {
        val dto = TwitchStreamsResponseDto(streams = emptyList())
        assertNull(dto.toSummary("Hades"))
    }

    @Test
    fun `toSummary aggregates count and viewers from streams`() {
        val dto =
            TwitchStreamsResponseDto(
                streams =
                    listOf(
                        TwitchStreamDto(id = "1", userName = "alice", viewerCount = 1_000, gameName = "Hades"),
                        TwitchStreamDto(id = "2", userName = "bob", viewerCount = 250, gameName = "Hades"),
                        TwitchStreamDto(id = "3", userName = "carol", viewerCount = 50, gameName = "Hades"),
                    ),
            )
        val summary = dto.toSummary("FallbackName")
        assertNotNull(summary)
        assertEquals(3, summary!!.streamCount)
        assertEquals(1_300, summary.totalViewers)
        assertEquals("Hades", summary.gameName)
    }

    @Test
    fun `toSummary uses fallback gameName when stream gameName is blank`() {
        val dto =
            TwitchStreamsResponseDto(
                streams = listOf(TwitchStreamDto(id = "1", userName = "x", viewerCount = 10, gameName = "")),
            )
        val summary = dto.toSummary("Cuphead")
        assertEquals("Cuphead", summary?.gameName)
    }

    @Test
    fun `parses streams response with snake_case fields`() {
        val raw =
            """
            {
              "data": [
                {
                  "id": "1",
                  "user_name": "Gaules",
                  "viewer_count": 18432,
                  "game_name": "Counter-Strike 2"
                }
              ],
              "pagination": { "cursor": "eyJiIjpudWxsfQ" }
            }
            """.trimIndent()
        val dto = json.decodeFromString(TwitchStreamsResponseDto.serializer(), raw)
        assertEquals(1, dto.streams.size)
        assertEquals("Gaules", dto.streams[0].userName)
        assertEquals(18_432, dto.streams[0].viewerCount)
        assertEquals("Counter-Strike 2", dto.streams[0].gameName)
        assertEquals("eyJiIjpudWxsfQ", dto.pagination?.cursor)
    }
}
