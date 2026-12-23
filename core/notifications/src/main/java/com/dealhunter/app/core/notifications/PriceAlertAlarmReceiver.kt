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
import kotlin.coroutines.cancellation.CancellationException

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
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val scheduler =
                    EntryPointAccessors
                        .fromApplication(
                            context.applicationContext,
                            BootEntryPoint::class.java,
                        ).priceAlertScheduler()

                scheduler.enqueueWorker()
                scheduler.schedule()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "PriceAlertAlarmReceiver falhou")
            } finally {
                pending.finish()
            }
        }
    }
}
