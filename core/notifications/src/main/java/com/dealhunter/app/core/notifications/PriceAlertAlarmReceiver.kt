package com.dealhunter.app.core.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.runBlocking
import timber.log.Timber

/**
 * Receiver disparado pelo [AlarmManager] no horário exato configurado pelo usuário.
 * Enfileira o [PriceAlertWorker] e agenda o próximo alarme.
 */
class PriceAlertAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        Timber.d("PriceAlertAlarmReceiver: alarme disparado")
        try {
            val scheduler =
                EntryPointAccessors
                    .fromApplication(
                        context.applicationContext,
                        BootEntryPoint::class.java,
                    ).priceAlertScheduler()

            scheduler.enqueueWorker()
            runBlocking { scheduler.schedule() }
        } catch (e: Exception) {
            Timber.e(e, "PriceAlertAlarmReceiver falhou")
        }
    }
}
