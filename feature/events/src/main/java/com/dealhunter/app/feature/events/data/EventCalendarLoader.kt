package com.dealhunter.app.feature.events.data

import android.content.Context
import com.dealhunter.app.core.domain.model.SaleEvent
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

private const val CALENDAR_ASSET = "sale_calendar.json"

@Singleton
class EventCalendarLoader
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val json: Json,
    ) {
        suspend fun loadEmbedded(): List<SaleEvent> = withContext(Dispatchers.IO) {
            runCatching {
                val raw =
                    context.assets
                        .open(CALENDAR_ASSET)
                        .bufferedReader()
                        .use { it.readText() }
                val dto = json.decodeFromString(SaleCalendarDto.serializer(), raw)
                dto.events.mapNotNull { it.toDomainOrNull() }.sortedBy { it.startDate }
            }.onFailure {
                Timber.e(it, "Failed to load embedded sale_calendar.json")
            }.getOrDefault(emptyList())
        }
    }
