package com.dealhunter.app.core.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import timber.log.Timber

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        try {
            PriceAlertNotificationChannel.createChannel(context)

            val entryPoint =
                EntryPointAccessors.fromApplication(
                    context.applicationContext,
                    BootEntryPoint::class.java,
                )

            // Alarme sempre reagendado (notificações + cache)
            runBlocking { entryPoint.priceAlertScheduler().schedule() }

            // Foreground service só se habilitado pelo usuário
            val pushEnabled =
                runBlocking {
                    entryPoint.notificationConfigDataStore().isPushEnabled().first()
                }
            if (pushEnabled) {
                PriceMonitorService.start(context)
            }
        } catch (e: Exception) {
            Timber.e(e, "BootReceiver falhou")
        }
    }
}
