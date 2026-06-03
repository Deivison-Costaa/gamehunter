package com.dealhunter.app.core.notifications

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import timber.log.Timber

/**
 * Foreground Service leve que mantém o processo vivo em background.
 * Garante que o AlarmManager dispare no horário mesmo com o app fechado.
 *
 * **Importante (Android 15+ / API 35):** FGS do tipo `dataSync` têm timeout cumulativo
 * (~6h em 24h). Ao atingir o limite, o sistema chama [onTimeout] e exige que o serviço pare
 * em segundos — caso contrário lança `ForegroundServiceDidNotStopInTimeException` (crash visto
 * em campo num Samsung Android 16). Tratamos [onTimeout] parando de forma limpa. Os alertas de
 * preço NÃO dependem deste serviço: são disparados por `AlarmManager.setExactAndAllowWhileIdle`
 * → `PriceAlertAlarmReceiver` → `PriceAlertWorker`, que acordam o app mesmo com o processo morto.
 * O serviço é reiniciado por `MainActivity.onStart()` quando o usuário reabre o app.
 */
class PriceMonitorService : Service() {
    companion object {
        private const val NOTIFICATION_ID = 3001

        fun start(context: Context) {
            try {
                context.startForegroundService(Intent(context, PriceMonitorService::class.java))
            } catch (e: Exception) {
                Timber.e(e, "PriceMonitorService: falha ao iniciar serviço")
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, PriceMonitorService::class.java))
        }
    }

    override fun onCreate() {
        super.onCreate()
        Timber.d("PriceMonitorService: onCreate")
        startForegroundNotification()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        Timber.d("PriceMonitorService: onStartCommand")
        // START_NOT_STICKY: o sistema NÃO reinicia o service após kill.
        // O service é iniciado pela MainActivity.onStart() enquanto o usuário usa o app.
        // START_STICKY causava loop de crashes em Android 12+ ao tentar reiniciar com o
        // processo em background (ForegroundServiceStartNotAllowedException).
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    /**
     * Android 15+ (API 35): o sistema avisa que o FGS `dataSync` atingiu o limite de tempo.
     * Precisamos parar em segundos, senão vem o `ForegroundServiceDidNotStopInTimeException`.
     */
    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    override fun onTimeout(
        startId: Int,
        fgsType: Int,
    ) {
        Timber.w("PriceMonitorService: onTimeout (FGS dataSync atingiu limite) — parando para evitar crash")
        stopGracefully()
    }

    private fun stopGracefully() {
        runCatching {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
        }.onFailure { Timber.e(it, "PriceMonitorService: falha ao parar no onTimeout") }
    }

    override fun onDestroy() {
        Timber.d("PriceMonitorService: onDestroy")
        super.onDestroy()
    }

    private fun startForegroundNotification() {
        val notification =
            NotificationCompat
                .Builder(this, PriceAlertNotificationChannel.WORKER_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("GameHunter")
                .setContentText("Monitorando preços de jogos")
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setSilent(true)
                .setOngoing(true)
                .build()

        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            } else {
                0
            },
        )
    }
}
