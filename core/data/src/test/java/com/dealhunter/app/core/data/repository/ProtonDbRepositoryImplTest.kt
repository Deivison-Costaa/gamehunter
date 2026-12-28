package com.dealhunter.app.core.data.repository

import com.dealhunter.app.core.domain.model.ProtonTier
import com.dealhunter.app.core.network.dto.protondb.ProtonDbReportDto
import com.dealhunter.app.core.network.service.ProtonDbApiService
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

class ProtonDbRepositoryImplTest {
    private val service = mockk<ProtonDbApiService>()
    private val repo = ProtonDbRepositoryImpl(service)

    private fun http(code: Int): HttpException {
        val body: ResponseBody = "boom".toResponseBody("text/plain".toMediaType())
        return HttpException(Response.error<Any>(code, body))
    }

    @Test
    fun `cancelamento da corrotina propaga em vez de virar resultado nulo`() = runTest {
        coEvery { service.getReport(7) } throws kotlinx.coroutines.CancellationException("cancelado")

        val r = runCatching { repo.getReport(7) }

        assertEquals(true, r.exceptionOrNull() is kotlinx.coroutines.CancellationException)
    }

    @Test
    fun `cache miss triggers network and writes cache`() = runTest {
        coEvery { service.getReport(1145360) } returns
            ProtonDbReportDto(tier = "platinum", total = 100, confidence = "strong")

        val result = repo.getReport(1145360)

        assertNotNull(result)
        assertEquals(ProtonTier.PLATINUM, result!!.tier)
        assertEquals(100, result.total)
        coVerify(exactly = 1) { service.getReport(1145360) }
    }

    @Test
    fun `cache hit fresh skips network on second call`() = runTest {
        coEvery { service.getReport(1091500) } returns
            ProtonDbReportDto(tier = "gold", total = 50)

        repo.getReport(1091500)
        val second = repo.getReport(1091500)

        assertEquals(ProtonTier.GOLD, second?.tier)
        coVerify(exactly = 1) { service.getReport(1091500) }
    }

    @Test
    fun `404 returns null and does not cache`() = runTest {
        coEvery { service.getReport(99999) } throws http(404)

        val result = repo.getReport(99999)

        assertNull(result)
        // Subsequent call should still hit the service (no negative cache).
        repo.getReport(99999)
        coVerify(exactly = 2) { service.getReport(99999) }
    }

    @Test
    fun `non-404 http error with no cache returns null`() = runTest {
        coEvery { service.getReport(500) } throws http(503)

        val result = repo.getReport(500)

        assertNull(result)
    }

    @Test
    fun `network exception with no cache returns null`() = runTest {
        coEvery { service.getReport(666) } throws RuntimeException("offline")

        val result = repo.getReport(666)

        assertNull(result)
    }

    @Test
    fun `unknown tier in API response returns null`() = runTest {
        coEvery { service.getReport(777) } returns
            ProtonDbReportDto(
                tier = "unknown_tier_xyz",
                total = 5,
                bestReportedTier = null,
                trendingTier = null,
            )

        val result = repo.getReport(777)

        assertNull(result)
    }

    @Test
    fun `mapper fallback chain picks bestReportedTier when tier is unknown`() = runTest {
        coEvery { service.getReport(888) } returns
            ProtonDbReportDto(
                tier = "garbage",
                total = 30,
                bestReportedTier = "gold",
                trendingTier = "platinum",
            )

        val result = repo.getReport(888)

        assertEquals(ProtonTier.GOLD, result?.tier)
    }
}
