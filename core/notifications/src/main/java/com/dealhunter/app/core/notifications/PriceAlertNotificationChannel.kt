package com.dealhunter.app.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

object PriceAlertNotificationChannel {
    const val CHANNEL_ID = "price_alerts"
    private const val CHANNEL_NAME = "Alertas de Preço"
    private const val CHANNEL_DESCRIPTION = "Notificações quando jogos atingem o preço desejado"

    const val WORKER_CHANNEL_ID = "price_alert_worker"
    private const val WORKER_CHANNEL_NAME = "Verificação de preços"
    private const val WORKER_CHANNEL_DESCRIPTION = "Execução em segundo plano para verificar promoções"

    fun createChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)

        val alertChannel =
            NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = CHANNEL_DESCRIPTION
            }

        val workerChannel =
            NotificationChannel(
                WORKER_CHANNEL_ID,
                WORKER_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = WORKER_CHANNEL_DESCRIPTION
                setShowBadge(false)
            }

        manager.createNotificationChannel(alertChannel)
        manager.createNotificationChannel(workerChannel)
    }
}
