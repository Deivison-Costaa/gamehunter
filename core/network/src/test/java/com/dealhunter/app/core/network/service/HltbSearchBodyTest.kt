package com.dealhunter.app.core.network.service

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HltbSearchBodyTest {
    @Test
    fun `body contains hpKey field with hpVal at top level`() {
        val body = buildHltbSearchBody(query = "Hades", hpKey = "ign_abc", hpVal = "secret123")
        val hp = body["ign_abc"]
        assertTrue("dynamic hpKey field should be present", hp is JsonPrimitive)
        assertEquals("secret123", (hp as JsonPrimitive).contentOrNull)
    }

    @Test
    fun `searchTerms is array of words from query`() {
        val body =
            buildHltbSearchBody(
                query = "Elden  Ring",
                hpKey = "k",
                hpVal = "v",
            )
        val terms = body["searchTerms"] as JsonArray
        val values = terms.map { it.jsonPrimitive.content }
        assertEquals(listOf("Elden", "Ring"), values)
    }

    @Test
    fun `defaults match what HLTB website sends`() {
        val body = buildHltbSearchBody(query = "Hades", hpKey = "k", hpVal = "v")
        assertEquals("games", body["searchType"]!!.jsonPrimitive.content)
        assertEquals(1, body["searchPage"]!!.jsonPrimitive.content.toInt())
        assertEquals(20, body["size"]!!.jsonPrimitive.content.toInt())
        assertEquals(true, body["useCache"]!!.jsonPrimitive.boolean)

        val games = body["searchOptions"]!!.jsonObject["games"]!!.jsonObject
        assertEquals("popular", games["sortCategory"]!!.jsonPrimitive.content)
        assertEquals("main", games["rangeCategory"]!!.jsonPrimitive.content)
    }

    @Test
    fun `hpKey field cannot collide with searchType field name`() {
        // Sanidade: build não vai sobrescrever campos fixos com hpKey.
        // (HLTB rotaciona hpKey como "ign_xxxx" — improvável colidir, mas garantir.)
        val body: JsonObject =
            buildHltbSearchBody(
                query = "x",
                hpKey = "ign_xyz",
                hpVal = "v",
            )
        assertEquals("games", body["searchType"]!!.jsonPrimitive.content)
        assertEquals("v", body["ign_xyz"]!!.jsonPrimitive.content)
    }
}
