package com.dealhunter.app.core.data.datastore

import java.time.DayOfWeek

enum class NotificationMode { DAILY, WEEKLY }

data class NotificationSchedule(
    val hour: Int = 12,
    val minute: Int = 0,
    val mode: NotificationMode = NotificationMode.DAILY,
    val weekday: DayOfWeek = DayOfWeek.MONDAY,
)
