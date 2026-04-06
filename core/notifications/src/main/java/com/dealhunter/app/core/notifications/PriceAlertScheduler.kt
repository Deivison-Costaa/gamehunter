package com.dealhunter.app.core.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.dealhunter.app.core.data.datastore.NotificationConfigDataStore
import com.dealhunter.app.core.data.datastore.NotificationMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import timber.log.Timber
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PriceAlertScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val notificationConfigDataStore: NotificationConfigDataStore,
) {
    companion object {
        const val WORK_NAME = "price_alert_check"
        private const val DAY_MS = 24L * 60 * 60 * 1000
        private const val WEEK_MS = 7L * DAY_MS
    }

    suspend fun schedule() {
        val schedule = notificationConfigDataStore.getSchedule().first()
        val initialDelayMs = NextRunCalculator.computeDelayMillis(ZonedDateTime.now(), schedule)
        val repeatIntervalMs = when (schedule.mode) {
            NotificationMode.DAILY -> DAY_MS
            NotificationMode.WEEKLY -> WEEK_MS
        }

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<PriceAlertWorker>(
            repeatIntervalMs, TimeUnit.MILLISECONDS,
        )
            .setConstraints(constraints)
            .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.REPLACE,
            request,
        )

        Timber.d(
            "PriceAlert agendado: %s %02d:%02d (delay inicial=%d ms, repetição=%d ms)",
            schedule.mode,
            schedule.hour,
            schedule.minute,
            initialDelayMs,
            repeatIntervalMs,
        )
    }

    fun cancel() {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    /** Dispara o worker imediatamente ignorando o dedup de 22h (para testes). */
    fun runNow() {
        val request = OneTimeWorkRequestBuilder<PriceAlertWorker>()
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .setInputData(workDataOf(PriceAlertWorker.KEY_BYPASS_DEDUP to true))
            .build()
        WorkManager.getInstance(context).enqueue(request)
    }
}
