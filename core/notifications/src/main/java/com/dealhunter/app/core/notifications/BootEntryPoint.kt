package com.dealhunter.app.core.notifications

import com.dealhunter.app.core.data.datastore.NotificationConfigDataStore
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface BootEntryPoint {
    fun priceAlertScheduler(): PriceAlertScheduler

    fun notificationConfigDataStore(): NotificationConfigDataStore
}
