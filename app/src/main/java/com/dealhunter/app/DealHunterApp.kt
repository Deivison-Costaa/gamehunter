package com.dealhunter.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.dealhunter.app.core.data.database.DatabaseCleanup
import com.dealhunter.app.core.notifications.PriceAlertNotificationChannel
import com.dealhunter.app.core.notifications.PriceAlertScheduler
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltAndroidApp
class DealHunterApp : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var priceAlertScheduler: PriceAlertScheduler
    @Inject lateinit var databaseCleanup: DatabaseCleanup

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }
        PriceAlertNotificationChannel.createChannel(this)
        appScope.launch { priceAlertScheduler.schedule() }
        appScope.launch { databaseCleanup.pruneOldData() }
    }
}
