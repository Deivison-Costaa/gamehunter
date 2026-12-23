package com.dealhunter.app.core.notifications

import com.dealhunter.app.core.data.datastore.NotificationMode
import com.dealhunter.app.core.data.datastore.NotificationSchedule
import java.time.Duration
import java.time.ZonedDateTime

/** Decide se a verificação de alertas ficou para trás e se isso merece destaque na tela. */
object AlertRunHealth {
    /** Folga depois do horário agendado antes de considerar a execução do ciclo perdida. */
    val CATCH_UP_TOLERANCE: Duration = Duration.ofHours(2)

    private fun period(schedule: NotificationSchedule): Duration = when (schedule.mode) {
        NotificationMode.DAILY -> Duration.ofDays(1)
        NotificationMode.WEEKLY -> Duration.ofDays(7)
    }

    /**
     * `true` se o ciclo atual já deveria ter rodado (passou o horário mais a tolerância) e a
     * última execução bem-sucedida é anterior ao início dele. Sem nenhuma execução registrada
     * (instalação nova) não há o que recuperar.
     */
    fun isOverdue(
        now: ZonedDateTime,
        schedule: NotificationSchedule,
        lastSuccessfulRunAt: Long,
    ): Boolean {
        if (lastSuccessfulRunAt <= 0L) return false
        val cycleStart = NextRunCalculator.currentCycleStartMillis(now, schedule)
        val deadline = cycleStart + CATCH_UP_TOLERANCE.toMillis()
        return now.toInstant().toEpochMilli() > deadline && lastSuccessfulRunAt < cycleStart
    }

    /** `true` se a última execução bem-sucedida tem mais que o dobro do intervalo configurado. */
    fun isStale(
        nowMillis: Long,
        schedule: NotificationSchedule,
        lastSuccessfulRunAt: Long,
    ): Boolean = lastSuccessfulRunAt > 0L && nowMillis - lastSuccessfulRunAt > period(schedule).toMillis() * 2
}
