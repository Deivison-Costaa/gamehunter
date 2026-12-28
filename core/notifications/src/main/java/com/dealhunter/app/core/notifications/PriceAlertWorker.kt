package com.dealhunter.app.core.notifications

import android.app.Notification
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.dealhunter.app.core.domain.util.suspendRunCatching
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import timber.log.Timber

@HiltWorker
class PriceAlertWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted params: WorkerParameters,
        private val runner: PriceAlertRunner,
        private val recorder: AlertRunRecorder,
    ) : CoroutineWorker(context, params) {
        companion object {
            const val KEY_BYPASS_DEDUP = "bypass_dedup"
            const val KEY_FAILURE_REASON = "failure_reason"
            private const val WORKER_NOTIFICATION_ID = 2001
        }

        override suspend fun getForegroundInfo(): ForegroundInfo {
            val notification = buildWorkerNotification()
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ForegroundInfo(
                    WORKER_NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
                )
            } else {
                ForegroundInfo(WORKER_NOTIFICATION_ID, notification)
            }
        }

        private fun buildWorkerNotification(): Notification = NotificationCompat
            .Builder(applicationContext, PriceAlertNotificationChannel.WORKER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("GameHunter")
            .setContentText("Verificando preços...")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setSilent(true)
            .build()

        override suspend fun doWork(): Result = suspendRunCatching {
            // Cap de tentativas: evita retry infinito em outage prolongado da API.
            if (runAttemptCount >= MAX_ATTEMPTS) {
                Timber.w("PriceAlertWorker: máximo de tentativas atingido, desistindo")
                recorder.recordFailure("máximo de tentativas atingido")
                return Result.failure(workDataOf(KEY_FAILURE_REASON to "máximo de tentativas atingido"))
            }
            // Promove a foreground para não ser encerrado em execuções longas (Android 14+), mas é
            // opcional: o sistema pode recusar (ForegroundServiceStartNotAllowedException, permissão
            // ou cota de dataSync) e a verificação deve rodar do mesmo jeito, só sem a promoção.
            try {
                setForeground(getForegroundInfo())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.w(e, "PriceAlertWorker: setForeground recusado, seguindo sem foreground")
            }
            val report = runner.run(bypassDedup = inputData.getBoolean(KEY_BYPASS_DEDUP, false))
            val decision = report.decide(attempt = runAttemptCount)
            suspendRunCatching { recorder.record(report, decision) }
                .onFailure { Timber.w(it, "PriceAlertWorker: não foi possível gravar o status da execução") }
            when (decision) {
                RunDecision.SUCCESS -> {
                    Timber.d("PriceAlertWorker: concluído com sucesso")
                    Result.success()
                }
                RunDecision.RETRY -> {
                    Timber.w("PriceAlertWorker: %s, nova tentativa", report.failureReason())
                    Result.retry()
                }
                RunDecision.FAILURE -> {
                    Timber.e("PriceAlertWorker: %s, desistindo", report.failureReason())
                    Result.failure(workDataOf(KEY_FAILURE_REASON to report.failureReason()))
                }
            }
        }.getOrElse { e ->
            Timber.e(e, "PriceAlertWorker falhou")
            suspendRunCatching { recorder.recordFailure("erro inesperado: ${e.javaClass.simpleName}") }
            Result.retry()
        }
    }
