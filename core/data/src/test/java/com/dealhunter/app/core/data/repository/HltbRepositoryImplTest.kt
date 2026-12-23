package com.dealhunter.app.core.data.repository

import com.dealhunter.app.core.data.database.dao.HltbCacheDao
import com.dealhunter.app.core.data.database.entity.HltbCacheEntity
import com.dealhunter.app.core.domain.repository.HltbLookupResult
import com.dealhunter.app.core.network.dto.hltb.HltbGameDto
import com.dealhunter.app.core.network.dto.hltb.HltbInitDto
import com.dealhunter.app.core.network.dto.hltb.HltbSearchResponseDto
import com.dealhunter.app.core.network.service.HltbApiService
import com.dealhunter.app.core.network.service.HltbEndpointResolver
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class HltbRepositoryImplTest {
    private val service = mockk<HltbApiService>()
    private val dao = mockk<HltbCacheDao>()
    private val resolver = mockk<HltbEndpointResolver>()
    private val repo = HltbRepositoryImpl(service, dao, resolver)

    private val fixedSession = HltbInitDto(token = "tok", hpKey = "ign_xx", hpVal = "vv")

    init {
        // O resolver retorna sempre um path fixo nos testes unitários
        coEvery { resolver.resolve() } returns "api/s/"
        coEvery { resolver.invalidate() } just Runs
    }

    private fun gameDto(
        name: String,
        mainSec: Long = 84_220,
        year: Int? = 2020,
    ): HltbGameDto = HltbGameDto(
        gameId = 1,
        gameName = name,
        gameImage = "img.jpg",
        releaseWorld = year,
        compMainSeconds = mainSec,
        compPlusSeconds = mainSec * 2,
        comp100Seconds = mainSec * 4,
        compAllSeconds = mainSec * 2,
    )

    private fun http(code: Int): HttpException {
        val body = "boom".toResponseBody("text/plain".toMediaType())
        return HttpException(Response.error<Any>(code, body))
    }

    @Test
    fun `cache hit fresh skips network`() = runTest {
        val now = System.currentTimeMillis()
        coEvery { dao.getByQuery("hades") } returns
            HltbCacheEntity(
                queryNorm = "hades",
                matchedName = "Hades",
                releaseYear = 2020,
                mainHours = 23.4,
                mainPlusHours = 48.5,
                completionistHours = 95.1,
                confidence = 1.0f,
                fetchedAt = now,
            )

        val result = repo.getTimes("Hades")

        assertEquals("Hades", result?.matchedName)
        assertEquals(23.4, result?.mainHours!!, 0.01)
        coVerify(exactly = 0) { service.init(any(), any()) }
        coVerify(exactly = 0) { service.search(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `cache miss triggers init and search and writes cache`() = runTest {
        coEvery { dao.getByQuery("hades") } returns null
        coEvery { service.init(any(), any()) } returns fixedSession
        coEvery { service.search(any(), "tok", "ign_xx", "vv", any()) } returns
            HltbSearchResponseDto(count = 1, data = listOf(gameDto("Hades")))
        val written = slot<HltbCacheEntity>()
        coEvery { dao.upsert(capture(written)) } just Runs

        val result = repo.getTimes("Hades")

        assertEquals("Hades", result?.matchedName)
        assertTrue("confidence should clear threshold", result!!.confidence >= 0.8f)
        coVerify(exactly = 1) { service.init(any(), any()) }
        coVerify(exactly = 1) { service.search(any(), any(), any(), any(), any()) }
        assertEquals("hades", written.captured.queryNorm)
        assertEquals("Hades", written.captured.matchedName)
    }

    @Test
    fun `empty result returns null and does not cache`() = runTest {
        coEvery { dao.getByQuery("xyz") } returns null
        coEvery { service.init(any(), any()) } returns fixedSession
        coEvery { service.search(any(), any(), any(), any(), any()) } returns
            HltbSearchResponseDto(count = 0, data = emptyList())

        val result = repo.getTimes("xyz")

        assertNull(result)
        coVerify(exactly = 0) { dao.upsert(any()) }
    }

    @Test
    fun `low similarity match returns null`() = runTest {
        coEvery { dao.getByQuery("hades") } returns null
        coEvery { service.init(any(), any()) } returns fixedSession
        coEvery { service.search(any(), any(), any(), any(), any()) } returns
            HltbSearchResponseDto(
                count = 1,
                data = listOf(gameDto("CompletelyDifferentGame")),
            )

        val result = repo.getTimes("Hades")

        assertNull(result)
        coVerify(exactly = 0) { dao.upsert(any()) }
    }

    @Test
    fun `match with no playtime data is rejected`() = runTest {
        coEvery { dao.getByQuery("ghost") } returns null
        coEvery { service.init(any(), any()) } returns fixedSession
        coEvery { service.search(any(), any(), any(), any(), any()) } returns
            HltbSearchResponseDto(
                count = 1,
                data = listOf(gameDto("Ghost", mainSec = 0).copy(compPlusSeconds = 0, comp100Seconds = 0)),
            )

        val result = repo.getTimes("Ghost")

        assertNull(result)
        coVerify(exactly = 0) { dao.upsert(any()) }
    }

    @Test
    fun `403 invalidates resolver and refreshes session then retries`() = runTest {
        coEvery { dao.getByQuery("hades") } returns null
        coEvery { service.init(any(), any()) } returnsMany
            listOf(
                HltbInitDto("tok1", "k1", "v1"),
                HltbInitDto("tok2", "k2", "v2"),
            )
        coEvery { service.search(any(), "tok1", "k1", "v1", any()) } throws http(403)
        coEvery { service.search(any(), "tok2", "k2", "v2", any()) } returns
            HltbSearchResponseDto(count = 1, data = listOf(gameDto("Hades")))
        coEvery { dao.upsert(any()) } just Runs

        val result = repo.getTimes("Hades")

        assertEquals("Hades", result?.matchedName)
        coVerify(exactly = 2) { service.init(any(), any()) }
        coVerify(exactly = 2) { service.search(any(), any(), any(), any(), any()) }
        coVerify(exactly = 1) { resolver.invalidate() }
    }

    @Test
    fun `404 also invalidates resolver (endpoint rotated) and retries`() = runTest {
        coEvery { dao.getByQuery("hades") } returns null
        coEvery { service.init(any(), any()) } returnsMany
            listOf(
                HltbInitDto("tok1", "k1", "v1"),
                HltbInitDto("tok2", "k2", "v2"),
            )
        coEvery { service.search(any(), "tok1", "k1", "v1", any()) } throws http(404)
        coEvery { service.search(any(), "tok2", "k2", "v2", any()) } returns
            HltbSearchResponseDto(count = 1, data = listOf(gameDto("Hades")))
        coEvery { dao.upsert(any()) } just Runs

        val result = repo.getTimes("Hades")

        assertEquals("Hades", result?.matchedName)
        coVerify(exactly = 2) { service.init(any(), any()) }
        coVerify(exactly = 2) { service.search(any(), any(), any(), any(), any()) }
        coVerify(exactly = 1) { resolver.invalidate() }
    }

    @Test
    fun `network failure returns stale cache when present`() = runTest {
        val stale =
            HltbCacheEntity(
                queryNorm = "hades",
                matchedName = "Hades",
                releaseYear = 2020,
                mainHours = 23.0,
                mainPlusHours = 48.0,
                completionistHours = 95.0,
                confidence = 1.0f,
                fetchedAt = 0L, // ancient
            )
        coEvery { dao.getByQuery("hades") } returns stale
        coEvery { service.init(any(), any()) } returns fixedSession
        coEvery { service.search(any(), any(), any(), any(), any()) } throws RuntimeException("offline")

        val result = repo.getTimes("Hades")

        assertEquals("Hades", result?.matchedName)
        assertEquals(23.0, result?.mainHours!!, 0.01)
    }

    @Test
    fun `network failure with no cache returns Error result`() = runTest {
        coEvery { dao.getByQuery("hades") } returns null
        coEvery { service.init(any(), any()) } returns fixedSession
        coEvery { service.search(any(), any(), any(), any(), any()) } throws RuntimeException("offline")

        val result = repo.getTimesResult("Hades")

        assertTrue(result is HltbLookupResult.Error)
    }

    @Test
    fun `disambiguation prefers exact name over more popular alternative`() = runTest {
        coEvery { dao.getByQuery("hades ii") } returns null
        coEvery { service.init(any(), any()) } returns fixedSession
        coEvery { service.search(any(), any(), any(), any(), any()) } returns
            HltbSearchResponseDto(
                count = 2,
                data =
                    listOf(
                        gameDto("Hades", year = 2020),
                        gameDto("Hades II", year = 2025),
                    ),
            )
        coEvery { dao.upsert(any()) } just Runs

        val result = repo.getTimes("Hades II")

        assertEquals("Hades II", result?.matchedName)
    }
}
