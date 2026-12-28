package com.dealhunter.app.core.notifications

import com.dealhunter.app.core.data.datastore.NotificationMode
import com.dealhunter.app.core.data.datastore.NotificationSchedule
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.ZonedDateTime

class NextRunCalculatorTest {
    private fun agora(texto: String) = ZonedDateTime.parse("$texto[America/Sao_Paulo]")

    private fun millis(texto: String) = agora(texto).toInstant().toEpochMilli()

    private val diario9 = NotificationSchedule(hour = 9, minute = 0, mode = NotificationMode.DAILY)

    @Test
    fun `proxima execucao diaria e sempre no futuro`() {
        val antes = NextRunCalculator.computeDelayMillis(agora("2026-05-01T08:00:00-03:00"), diario9)
        val depois = NextRunCalculator.computeDelayMillis(agora("2026-05-01T10:00:00-03:00"), diario9)
        val exato = NextRunCalculator.computeDelayMillis(agora("2026-05-01T09:00:00-03:00"), diario9)

        assertEquals(60 * 60 * 1000L, antes)
        assertEquals(23 * 60 * 60 * 1000L, depois)
        assertEquals(24 * 60 * 60 * 1000L, exato)
    }

    private fun inicioDoCiclo(
        agora: String,
        agenda: NotificationSchedule,
    ) = NextRunCalculator.currentCycleStartMillis(agora(agora), agenda)

    @Test
    fun `inicio do ciclo diario e o horario agendado mais recente`() {
        assertEquals(millis("2026-05-01T09:00:00-03:00"), inicioDoCiclo("2026-05-01T10:00:00-03:00", diario9))
        assertEquals(millis("2026-04-30T09:00:00-03:00"), inicioDoCiclo("2026-05-01T08:59:00-03:00", diario9))
        assertEquals(millis("2026-05-01T09:00:00-03:00"), inicioDoCiclo("2026-05-01T09:00:00-03:00", diario9))
    }

    @Test
    fun `inicio do ciclo semanal e a ultima ocorrencia do dia da semana`() {
        val segunda9 = NotificationSchedule(hour = 9, minute = 0, mode = NotificationMode.WEEKLY, weekday = DayOfWeek.MONDAY)

        // 2026-05-01 é sexta-feira; a segunda anterior é 2026-04-27.
        assertEquals(millis("2026-04-27T09:00:00-03:00"), inicioDoCiclo("2026-05-01T10:00:00-03:00", segunda9))
        // Na própria segunda antes do horário, vale a segunda da semana anterior.
        assertEquals(millis("2026-04-20T09:00:00-03:00"), inicioDoCiclo("2026-04-27T08:00:00-03:00", segunda9))
    }
}
