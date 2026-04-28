package com.dealhunter.app.core.data.repository

import android.content.Context
import com.dealhunter.app.core.data.database.dao.EventCalendarCacheDao
import com.dealhunter.app.core.data.database.entity.EventCalendarCacheEntity
import com.dealhunter.app.core.network.dto.salecalendar.SaleCalendarDto
import com.dealhunter.app.core.network.dto.salecalendar.SaleEventDto
import com.dealhunter.app.core.network.service.SaleCalendarApiService
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EventCalendarRepositoryImplTest {
    private val context = mockk<Context>()
    private val service = mockk<SaleCalendarApiService>()
    private val dao = mockk<EventCalendarCacheDao>()
    private val repo = EventCalendarRepositoryImpl(context, service, dao)

    private val cacheKey = "default"
    private val ttlMs = 24L * 60 * 60 * 1_000

    private val sampleDto =
        SaleCalendarDto(
            version = "2026.04",
            lastUpdated = "2026-04-28",
            source = "test",
            events =
                listOf(
                    SaleEventDto(
                        id = "summer-sale-2026",
                        name = "Summer Sale 2026",
                        type = "MAJOR_SALE",
                        platform = "STEAM",
                        startDate = "2026-06-25T18:00:00Z",
                        endDate = "2026-07-09T18:00:00Z",
                        emoji = "☀️",
                        isMajor = true,
                    ),
                ),
        )

    private val samplePayload =
        """
        {
          "version": "cache",
          "lastUpdated": "2026-04-01",
          "events": [
            {
              "id": "stale-event",
              "name": "Stale Event",
              "type": "THEMED_FEST",
              "platform": "STEAM",
              "startDate": "2026-04-01T00:00:00Z",
              "endDate": "2026-04-08T00:00:00Z"
            }
          ]
        }
        """.trimIndent()

    @Test
    fun `cache fresh returns cached data without hitting the network`() = runTest {
        val freshEntity =
            EventCalendarCacheEntity(
                cacheKey = cacheKey,
                payload = samplePayload,
                fetchedAt = System.currentTimeMillis() - 1_000,
            )
        coEvery { dao.get(cacheKey) } returns freshEntity

        val events = repo.loadEvents()

        assertEquals(1, events.size)
        assertEquals("stale-event", events[0].id)
        coVerify(exactly = 0) { service.getCalendar() }
        coVerify(exactly = 0) { dao.upsert(any()) }
    }

    @Test
    fun `cache miss with successful fetch writes new cache and returns events`() = runTest {
        coEvery { dao.get(cacheKey) } returns null
        coEvery { service.getCalendar() } returns sampleDto
        val captured = slot<EventCalendarCacheEntity>()
        coEvery { dao.upsert(capture(captured)) } just Runs

        val events = repo.loadEvents()

        assertEquals(1, events.size)
        assertEquals("summer-sale-2026", events[0].id)
        assertTrue(captured.captured.payload.contains("Summer Sale 2026"))
        assertEquals(cacheKey, captured.captured.cacheKey)
    }

    @Test
    fun `expired cache with successful fetch refreshes and returns new events`() = runTest {
        val expiredEntity =
            EventCalendarCacheEntity(
                cacheKey = cacheKey,
                payload = samplePayload,
                fetchedAt = System.currentTimeMillis() - ttlMs - 1_000,
            )
        coEvery { dao.get(cacheKey) } returns expiredEntity
        coEvery { service.getCalendar() } returns sampleDto
        coEvery { dao.upsert(any()) } just Runs

        val events = repo.loadEvents()

        assertEquals(1, events.size)
        assertEquals("summer-sale-2026", events[0].id)
        coVerify(exactly = 1) { dao.upsert(any()) }
    }

    @Test
    fun `expired cache with network failure falls back to stale cache`() = runTest {
        val staleEntity =
            EventCalendarCacheEntity(
                cacheKey = cacheKey,
                payload = samplePayload,
                fetchedAt = System.currentTimeMillis() - ttlMs - 1_000,
            )
        coEvery { dao.get(cacheKey) } returns staleEntity
        coEvery { service.getCalendar() } throws RuntimeException("offline")

        val events = repo.loadEvents()

        assertNotNull(events)
        assertEquals(1, events.size)
        assertEquals("stale-event", events[0].id)
        coVerify(exactly = 0) { dao.upsert(any()) }
    }
}
