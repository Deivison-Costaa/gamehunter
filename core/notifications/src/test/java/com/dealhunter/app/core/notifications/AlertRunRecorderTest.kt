package com.dealhunter.app.core.notifications

import com.dealhunter.app.core.data.datastore.AlertRunResult
import com.dealhunter.app.core.data.datastore.AlertRunStatus
import com.dealhunter.app.core.data.datastore.AlertRunStatusStore
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class AlertRunRecorderTest {
    private val agora = Instant.parse("2026-05-01T10:00:00Z")
    private val clock = Clock.fixed(agora, ZoneOffset.UTC)
    private val store = mockk<AlertRunStatusStore>()
    private val salvo = slot<AlertRunStatus>()
    private val anterior = AlertRunStatus(lastRunAt = 1L, lastSuccessfulRunAt = 500L, result = AlertRunResult.OK)

    private fun recorder(): AlertRunRecorder {
        coEvery { store.getStatusOnce() } returns anterior
        coEvery { store.save(capture(salvo)) } returns Unit
        return AlertRunRecorder(store, clock)
    }

    @Test
    fun `sucesso grava a hora e atualiza a ultima execucao bem sucedida`() = runTest {
        recorder().record(RunReport(batchesTotal = 3, batchesFailed = 0, gamesChecked = 10, alertsFound = 2), RunDecision.SUCCESS)

        with(salvo.captured) {
            assertEquals(agora.toEpochMilli(), lastRunAt)
            assertEquals(agora.toEpochMilli(), lastSuccessfulRunAt)
            assertEquals(AlertRunResult.OK, result)
            assertEquals(10, gamesChecked)
            assertEquals(2, alertsFound)
            assertNull(failureReason)
        }
    }

    @Test
    fun `falha parcial guarda n de m e preserva a ultima execucao bem sucedida`() = runTest {
        recorder().record(RunReport(batchesTotal = 3, batchesFailed = 1), RunDecision.RETRY)

        with(salvo.captured) {
            assertEquals(AlertRunResult.PARTIAL, result)
            assertEquals(500L, lastSuccessfulRunAt)
            assertEquals(1, batchesFailed)
            assertEquals("1 de 3 lotes de preços falharam", failureReason)
        }
    }

    @Test
    fun `desistir no teto de tentativas grava falha`() = runTest {
        recorder().record(RunReport(batchesTotal = 3, batchesFailed = 3), RunDecision.FAILURE)

        assertEquals(AlertRunResult.FAILED, salvo.captured.result)
        assertEquals(500L, salvo.captured.lastSuccessfulRunAt)
    }

    @Test
    fun `excecao grava o motivo sem apagar o resto do status`() = runTest {
        recorder().recordFailure("erro inesperado: IOException")

        coVerify { store.save(any()) }
        with(salvo.captured) {
            assertEquals(AlertRunResult.FAILED, result)
            assertEquals("erro inesperado: IOException", failureReason)
            assertEquals(500L, lastSuccessfulRunAt)
            assertEquals(agora.toEpochMilli(), lastRunAt)
        }
    }
}
