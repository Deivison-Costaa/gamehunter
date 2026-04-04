package com.dealhunter.app.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

object PriceAlertNotificationChannel {
    const val CHANNEL_ID = "price_alerts"
    private const val CHANNEL_NAME = "Alertas de Preço"
    private const val CHANNEL_DESCRIPTION = "Notificações quando jogos atingem o preço desejado"

    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = CHANNEL_DESCRIPTION
        }
        context.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(channel)
    }
}
