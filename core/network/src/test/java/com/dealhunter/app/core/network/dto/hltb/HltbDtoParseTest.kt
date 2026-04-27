package com.dealhunter.app.core.network.dto.hltb

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HltbDtoParseTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
        }

    private fun loadFixture(name: String): String {
        val stream =
            checkNotNull(javaClass.getResourceAsStream("/hltb/$name")) {
                "fixture /hltb/$name not on classpath"
            }
        return stream.bufferedReader().use { it.readText() }
    }

    @Test
    fun `parses init response`() {
        val dto = json.decodeFromString(HltbInitDto.serializer(), loadFixture("init.json"))
        assertEquals("FIXTURE_TOKEN_BASE64", dto.token)
        assertEquals("ign_fixture123", dto.hpKey)
        assertEquals("fixturehpval456", dto.hpVal)
    }

    @Test
    fun `parses Hades search response and finds Hades as top hit`() {
        val dto =
            json.decodeFromString(
                HltbSearchResponseDto.serializer(),
                loadFixture("search_hades.json"),
            )
        assertTrue("count should be > 0", dto.count > 0)
        assertTrue("data should not be empty", dto.data.isNotEmpty())

        val top = dto.data.first()
        assertEquals("Hades", top.gameName)
        assertEquals(62941, top.gameId)
        assertEquals(2020, top.releaseWorld)
        assertNotNull(top.gameImage)
        // Tempos em segundos — Hades main story ~23h. Aceitar uma faixa folgada
        // pra fixture não quebrar quando HLTB recalibra.
        assertTrue(
            "comp_main should be > 0 seconds (got ${top.compMainSeconds})",
            top.compMainSeconds > 0,
        )
        assertTrue(
            "comp_100 should be > comp_main",
            top.comp100Seconds > top.compMainSeconds,
        )
    }

    @Test
    fun `parses Hades search response and disambiguates Hades II`() {
        val dto =
            json.decodeFromString(
                HltbSearchResponseDto.serializer(),
                loadFixture("search_hades.json"),
            )
        // Top hit é "Hades", não "Hades II" — confirma que a popularidade resolve a desambiguação.
        val names = dto.data.take(3).map { it.gameName }
        assertEquals("Hades", names.first())
        assertTrue(
            "Hades II should appear in top results too: $names",
            names.any { it == "Hades II" },
        )
    }

    @Test
    fun `parses empty search response without crashing`() {
        val dto =
            json.decodeFromString(
                HltbSearchResponseDto.serializer(),
                loadFixture("search_empty.json"),
            )
        assertEquals(0, dto.count)
        assertTrue("data should be empty", dto.data.isEmpty())
    }
}
