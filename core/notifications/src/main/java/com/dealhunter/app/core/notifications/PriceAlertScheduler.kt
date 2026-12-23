package com.dealhunter.app.core.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.dealhunter.app.core.data.datastore.AlertRunStatusStore
import com.dealhunter.app.core.data.datastore.NotificationConfigDataStore
import com.dealhunter.app.core.data.datastore.NotificationSchedule
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import timber.log.Timber
import java.time.Clock
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PriceAlertScheduler
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val notificationConfigDataStore: NotificationConfigDataStore,
        private val alertRunStatusStore: AlertRunStatusStore,
        private val clock: Clock,
    ) {
        companion object {
            const val WORK_NAME = "price_alert_oneshot"
            private const val LEGACY_PERIODIC_WORK = "price_alert_check"
            private const val ALARM_REQUEST_CODE = 9001
        }

        private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        /** Agenda o alarme exato para o próximo horário configurado. */
        suspend fun schedule() {
            // Cancela trabalho periódico legado (migrado para AlarmManager + OneTimeWork)
            WorkManager.getInstance(context).cancelUniqueWork(LEGACY_PERIODIC_WORK)

            val schedule = notificationConfigDataStore.getSchedule().first()
            val now = ZonedDateTime.now(clock)
            val delayMs = NextRunCalculator.computeDelayMillis(now, schedule)
            val triggerAtMs = clock.millis() + delayMs
            val pendingIntent = buildAlarmPendingIntent()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
                Timber.d(
                    "PriceAlert agendado (inexato — sem permissão EXACT): %s %02d:%02d (trigger em %d ms)",
                    schedule.mode,
                    schedule.hour,
                    schedule.minute,
                    delayMs,
                )
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
                Timber.d(
                    "PriceAlert agendado (exato): %s %02d:%02d (trigger em %d ms)",
                    schedule.mode,
                    schedule.hour,
                    schedule.minute,
                    delayMs,
                )
            }
            catchUpIfOverdue(now, schedule)
        }

        /**
         * Recupera um ciclo perdido (aparelho desligado, alarme cancelado pelo sistema ou
         * app forçado a parar): se o horário do ciclo atual já passou há mais que a tolerância e
         * nenhuma verificação concluiu desde então, roda o worker agora. Chamado junto do
         * [schedule] na abertura do app, no boot e na atualização.
         */
        private suspend fun catchUpIfOverdue(
            now: ZonedDateTime,
            schedule: NotificationSchedule,
        ) {
            val lastSuccessful = alertRunStatusStore.getStatusOnce().lastSuccessfulRunAt
            if (AlertRunHealth.isOverdue(now, schedule, lastSuccessful)) {
                Timber.w("PriceAlert: ciclo perdido (última verificação OK em %d), rodando agora", lastSuccessful)
                enqueueWorker()
            }
        }

        /** Reagenda o alarme. Chamado ao mudar configurações. */
        suspend fun reschedule() = schedule()

        fun cancel() {
            alarmManager.cancel(buildAlarmPendingIntent())
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }

        /** Enfileira o worker com constraint de rede. Chamado pelo AlarmReceiver. */
        fun enqueueWorker() {
            val constraints =
                Constraints
                    .Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            val request =
                OneTimeWorkRequestBuilder<PriceAlertWorker>()
                    .setConstraints(constraints)
                    .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 5, TimeUnit.MINUTES)
                    .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }

        /** Dispara o worker imediatamente ignorando o dedup de 22h (para testes). */
        fun runNow() {
            val request =
                OneTimeWorkRequestBuilder<PriceAlertWorker>()
                    .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                    .setInputData(workDataOf(PriceAlertWorker.KEY_BYPASS_DEDUP to true))
                    .build()
            WorkManager.getInstance(context).enqueue(request)
        }

        private fun buildAlarmPendingIntent(): PendingIntent {
            val intent = Intent(context, PriceAlertAlarmReceiver::class.java)
            return PendingIntent.getBroadcast(
                context,
                ALARM_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
