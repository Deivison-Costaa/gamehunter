package com.dealhunter.app.core.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_TIMEZONE_CHANGED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }

        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                PriceAlertNotificationChannel.createChannel(context)

                val entryPoint =
                    EntryPointAccessors.fromApplication(
                        context.applicationContext,
                        BootEntryPoint::class.java,
                    )

                entryPoint.priceAlertScheduler().schedule()
                // PriceMonitorService é iniciado pela MainActivity quando o app
                // está em foreground — não iniciar aqui para evitar
                // ForegroundServiceStartNotAllowedException no Android 12+.
            } catch (e: Exception) {
                Timber.e(e, "BootReceiver falhou")
            } finally {
                pending.finish()
            }
        }
    }
}
