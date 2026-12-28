package com.dealhunter.app.core.notifications

import com.dealhunter.app.core.data.datastore.NotificationMode
import com.dealhunter.app.core.data.datastore.NotificationSchedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class AlertRunHealthTest {
    private val diario9 = NotificationSchedule(hour = 9, minute = 0, mode = NotificationMode.DAILY)

    private fun agora(texto: String): ZonedDateTime = ZonedDateTime.ofInstant(Instant.parse(texto), ZoneId.of("UTC"))

    private fun millis(texto: String) = Instant.parse(texto).toEpochMilli()

    @Test
    fun `sem nenhuma execucao registrada nao ha o que recuperar`() {
        assertFalse(AlertRunHealth.isOverdue(agora("2026-05-01T20:00:00Z"), diario9, lastSuccessfulRunAt = 0L))
    }

    @Test
    fun `execucao de hoje ja concluida nao esta atrasada`() {
        val ultima = millis("2026-05-01T09:01:00Z")
        assertFalse(AlertRunHealth.isOverdue(agora("2026-05-01T20:00:00Z"), diario9, ultima))
    }

    @Test
    fun `ciclo de hoje sem execucao depois da tolerancia esta atrasado`() {
        val ontem = millis("2026-04-30T09:01:00Z")
        assertTrue(AlertRunHealth.isOverdue(agora("2026-05-01T11:30:00Z"), diario9, ontem))
    }

    @Test
    fun `dentro da tolerancia o worker normal ainda pode estar rodando`() {
        val ontem = millis("2026-04-30T09:01:00Z")
        assertFalse(AlertRunHealth.isOverdue(agora("2026-05-01T10:30:00Z"), diario9, ontem))
    }

    @Test
    fun `agenda semanal so cobra a execucao da semana`() {
        val segunda9 = NotificationSchedule(hour = 9, minute = 0, mode = NotificationMode.WEEKLY, weekday = java.time.DayOfWeek.MONDAY)
        val semanaPassada = millis("2026-04-20T09:01:00Z")
        // 2026-05-01 é sexta: a segunda de 27/04 já devia ter rodado.
        assertTrue(AlertRunHealth.isOverdue(agora("2026-05-01T12:00:00Z"), segunda9, semanaPassada))
        assertFalse(AlertRunHealth.isOverdue(agora("2026-05-01T12:00:00Z"), segunda9, millis("2026-04-27T09:05:00Z")))
    }

    @Test
    fun `destaque so passa de duas vezes o intervalo`() {
        val agora = millis("2026-05-10T12:00:00Z")
        assertFalse(AlertRunHealth.isStale(agora, diario9, millis("2026-05-08T13:00:00Z")))
        assertTrue(AlertRunHealth.isStale(agora, diario9, millis("2026-05-08T11:00:00Z")))
        assertFalse(AlertRunHealth.isStale(agora, diario9, lastSuccessfulRunAt = 0L))
        assertEquals(false, AlertRunHealth.isStale(agora, diario9, 0L))
    }
}
