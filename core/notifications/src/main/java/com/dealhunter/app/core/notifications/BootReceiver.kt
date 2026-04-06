package com.dealhunter.app.core.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.runBlocking
import timber.log.Timber

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        try {
            PriceAlertNotificationChannel.createChannel(context)

            val scheduler = EntryPointAccessors.fromApplication(
                context.applicationContext,
                BootEntryPoint::class.java,
            ).priceAlertScheduler()

            runBlocking { scheduler.schedule() }
        } catch (e: Exception) {
            Timber.e(e, "BootReceiver falhou ao re-agendar worker")
        }
    }
}
