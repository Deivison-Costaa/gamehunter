package com.dealhunter.app.core.network.service

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Builds the POST body for `/api/find`. The HLTB API requires the dynamic
 * `hpKey: hpVal` pair to be present BOTH in headers and inside this JSON body —
 * if missing, the server returns 400.
 *
 * Defaults mirror the values the website uses on a fresh search with no filters.
 */
fun buildHltbSearchBody(
    query: String,
    hpKey: String,
    hpVal: String,
    page: Int = 1,
    size: Int = 20,
): JsonObject = buildJsonObject {
    put("searchType", "games")
    put(
        "searchTerms",
        buildJsonArray {
            query
                .trim()
                .split(" ")
                .filter { it.isNotEmpty() }
                .forEach { add(it) }
        },
    )
    put("searchPage", page)
    put("size", size)
    put(
        "searchOptions",
        buildJsonObject {
            put(
                "games",
                buildJsonObject {
                    put("userId", 0)
                    put("platform", "")
                    put("sortCategory", "popular")
                    put("rangeCategory", "main")
                    put(
                        "rangeTime",
                        buildJsonObject {
                            put("min", 0)
                            put("max", 0)
                        },
                    )
                    put(
                        "gameplay",
                        buildJsonObject {
                            put("perspective", "")
                            put("flow", "")
                            put("genre", "")
                            put("difficulty", "")
                        },
                    )
                    put(
                        "rangeYear",
                        buildJsonObject {
                            put("min", "")
                            put("max", "")
                        },
                    )
                    put("modifier", "")
                },
            )
            put("users", buildJsonObject { put("sortCategory", "postcount") })
            put("lists", buildJsonObject { put("sortCategory", "follows") })
            put("filter", "")
            put("sort", 0)
            put("randomizer", 0)
        },
    )
    put("useCache", true)
    put(hpKey, hpVal)
}
