package com.dealhunter.app.core.notifications

import com.dealhunter.app.core.data.datastore.NotificationMode
import com.dealhunter.app.core.data.datastore.NotificationSchedule
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters

object NextRunCalculator {
    /**
     * Calcula quantos milissegundos faltam a partir de [now] até o próximo instante-alvo
     * definido por [schedule]. O resultado é sempre ≥ 1 segundo (garante progresso).
     */
    fun computeDelayMillis(
        now: ZonedDateTime,
        schedule: NotificationSchedule,
    ): Long {
        // Grace period: se o alvo passou há menos de 2 minutos, considera ainda válido para hoje
        // (evita que pressionar OK exatamente no horário empurre para amanhã)
        val graceCutoff = now.minusMinutes(2)
        val target =
            when (schedule.mode) {
                NotificationMode.DAILY -> {
                    val candidate =
                        now
                            .toLocalDate()
                            .atTime(schedule.hour, schedule.minute)
                            .atZone(now.zone)
                    if (candidate.isBefore(graceCutoff)) candidate.plusDays(1) else candidate
                }
                NotificationMode.WEEKLY -> {
                    val candidateDate =
                        now
                            .toLocalDate()
                            .with(TemporalAdjusters.nextOrSame(schedule.weekday))
                    val candidate =
                        candidateDate
                            .atTime(schedule.hour, schedule.minute)
                            .atZone(now.zone)
                    if (candidate.isBefore(graceCutoff)) candidate.plusWeeks(1) else candidate
                }
            }
        val delayMs = target.toInstant().toEpochMilli() - now.toInstant().toEpochMilli()
        return maxOf(delayMs, 1_000L)
    }
}
