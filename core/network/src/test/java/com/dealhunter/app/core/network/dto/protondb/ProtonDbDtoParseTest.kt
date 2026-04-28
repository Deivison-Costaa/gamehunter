package com.dealhunter.app.core.network.dto.protondb

import com.dealhunter.app.core.domain.model.ProtonTier
import com.dealhunter.app.core.network.mapper.ProtonDbMapper.toDomain
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ProtonDbDtoParseTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
        }

    private fun loadFixture(name: String): String {
        val stream =
            checkNotNull(javaClass.getResourceAsStream("/protondb/$name")) {
                "fixture /protondb/$name not on classpath"
            }
        return stream.bufferedReader().use { it.readText() }
    }

    private fun parse(name: String): ProtonDbReportDto = json.decodeFromString(ProtonDbReportDto.serializer(), loadFixture(name))

    @Test
    fun `parses platinum report`() {
        val dto = parse("reports_platinum.json")
        assertEquals("platinum", dto.tier)
        assertEquals(312, dto.total)
        assertEquals(ProtonTier.PLATINUM, dto.toDomain()?.tier)
    }

    @Test
    fun `parses gold report`() {
        val dto = parse("reports_gold.json")
        assertEquals("gold", dto.tier)
        assertEquals(ProtonTier.GOLD, dto.toDomain()?.tier)
    }

    @Test
    fun `parses silver report`() {
        val dto = parse("reports_silver.json")
        assertEquals(ProtonTier.SILVER, dto.toDomain()?.tier)
    }

    @Test
    fun `parses bronze report`() {
        val dto = parse("reports_bronze.json")
        assertEquals(ProtonTier.BRONZE, dto.toDomain()?.tier)
    }

    @Test
    fun `parses borked report`() {
        val dto = parse("reports_borked.json")
        assertEquals(ProtonTier.BORKED, dto.toDomain()?.tier)
    }

    @Test
    fun `parses pending report`() {
        val dto = parse("reports_pending.json")
        assertEquals(ProtonTier.PENDING, dto.toDomain()?.tier)
    }

    @Test
    fun `mapper falls back to bestReportedTier when tier is unknown`() {
        val dto =
            ProtonDbReportDto(
                tier = "garbage",
                total = 50,
                bestReportedTier = "gold",
                trendingTier = "silver",
            )
        val mapped = dto.toDomain()
        assertNotNull(mapped)
        assertEquals(ProtonTier.GOLD, mapped!!.tier)
    }

    @Test
    fun `mapper falls back to trendingTier when both tier and bestReported are unknown`() {
        val dto =
            ProtonDbReportDto(
                tier = null,
                total = 5,
                bestReportedTier = null,
                trendingTier = "silver",
            )
        assertEquals(ProtonTier.SILVER, dto.toDomain()?.tier)
    }

    @Test
    fun `mapper returns null when every tier field is unknown`() {
        val dto =
            ProtonDbReportDto(
                tier = "alien",
                total = 99,
                bestReportedTier = "🤷",
                trendingTier = null,
            )
        assertNull(dto.toDomain())
    }

    @Test
    fun `parses minimal payload missing optional fields`() {
        val raw = """{ "tier": "gold", "total": 10 }"""
        val dto = json.decodeFromString(ProtonDbReportDto.serializer(), raw)
        assertEquals("gold", dto.tier)
        assertEquals(10, dto.total)
        assertEquals(null, dto.confidence)
        assertEquals(null, dto.bestReportedTier)
        assertEquals(ProtonTier.GOLD, dto.toDomain()?.tier)
    }

    @Test
    fun `negative total is coerced to zero on mapping`() {
        val dto = ProtonDbReportDto(tier = "platinum", total = -1)
        assertEquals(0, dto.toDomain()?.total)
    }
}
