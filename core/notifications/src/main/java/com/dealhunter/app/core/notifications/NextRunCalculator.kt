package com.dealhunter.app.core.notifications

import com.dealhunter.app.core.data.datastore.NotificationMode
import com.dealhunter.app.core.data.datastore.NotificationSchedule
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters

object NextRunCalculator {
    /**
     * Calcula quantos milissegundos faltam a partir de [now] até o próximo instante-alvo
     * definido por [schedule]. O target é sempre estritamente no futuro — se o horário
     * configurado já passou (ou é exatamente agora), avança para o próximo ciclo.
     */
    fun computeDelayMillis(
        now: ZonedDateTime,
        schedule: NotificationSchedule,
    ): Long {
        val target =
            when (schedule.mode) {
                NotificationMode.DAILY -> {
                    val today =
                        now
                            .toLocalDate()
                            .atTime(schedule.hour, schedule.minute)
                            .atZone(now.zone)
                    if (today.isAfter(now)) today else today.plusDays(1)
                }
                NotificationMode.WEEKLY -> {
                    val candidate =
                        now
                            .toLocalDate()
                            .with(TemporalAdjusters.nextOrSame(schedule.weekday))
                            .atTime(schedule.hour, schedule.minute)
                            .atZone(now.zone)
                    if (candidate.isAfter(now)) candidate else candidate.plusWeeks(1)
                }
            }
        return target.toInstant().toEpochMilli() - now.toInstant().toEpochMilli()
    }

    /**
     * Início do ciclo atual: o instante agendado mais recente que não está no futuro em relação a
     * [now]. Um alerta já notificado a partir desse instante pertence ao ciclo corrente e não
     * deve ser repetido; um enviado antes (inclusive por uma execução atrasada) é de ciclo anterior.
     */
    fun currentCycleStartMillis(
        now: ZonedDateTime,
        schedule: NotificationSchedule,
    ): Long {
        val start =
            when (schedule.mode) {
                NotificationMode.DAILY -> {
                    val today =
                        now
                            .toLocalDate()
                            .atTime(schedule.hour, schedule.minute)
                            .atZone(now.zone)
                    if (today.isAfter(now)) today.minusDays(1) else today
                }
                NotificationMode.WEEKLY -> {
                    val candidate =
                        now
                            .toLocalDate()
                            .with(TemporalAdjusters.previousOrSame(schedule.weekday))
                            .atTime(schedule.hour, schedule.minute)
                            .atZone(now.zone)
                    if (candidate.isAfter(now)) candidate.minusWeeks(1) else candidate
                }
            }
        return start.toInstant().toEpochMilli()
    }
}
