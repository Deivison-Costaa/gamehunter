package com.dealhunter.app.core.data.repository

import android.content.Context
import com.dealhunter.app.core.data.database.dao.EventCalendarCacheDao
import com.dealhunter.app.core.data.database.entity.EventCalendarCacheEntity
import com.dealhunter.app.core.domain.model.SaleEvent
import com.dealhunter.app.core.domain.repository.EventCalendarRepository
import com.dealhunter.app.core.domain.util.suspendRunCatching
import com.dealhunter.app.core.network.dto.salecalendar.SaleCalendarDto
import com.dealhunter.app.core.network.mapper.toDomainEvents
import com.dealhunter.app.core.network.service.SaleCalendarApiService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EventCalendarRepositoryImpl
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val service: SaleCalendarApiService,
        private val dao: EventCalendarCacheDao,
    ) : EventCalendarRepository {
        private companion object {
            const val CACHE_KEY = "default"
            const val CACHE_TTL_MS = 24L * 60 * 60 * 1_000 // 24 hours
            const val EMBEDDED_ASSET = "sale_calendar.json"
        }

        private val json =
            Json {
                ignoreUnknownKeys = true
                isLenient = true
            }

        override suspend fun loadEvents(): List<SaleEvent> {
            val now = System.currentTimeMillis()
            val cached = dao.get(CACHE_KEY)

            if (cached != null && now - cached.fetchedAt < CACHE_TTL_MS) {
                parseRaw(cached.payload)?.let { return it }
            }

            // getOrNull() retorna emptyList() (não null) quando o fetch foi bem-sucedido
            // mas não produziu eventos (ex.: todos no passado). Nesse caso ainda é necessário
            // cair no fallback para cached/embedded — tratamos null e emptyList igualmente.
            val fetched = suspendRunCatching { fetchAndCache(now) }
                .onFailure { Timber.w(it, "Sale calendar fetch failed, falling back") }
                .getOrNull()

            return if (!fetched.isNullOrEmpty()) {
                fetched
            } else {
                cached?.let { parseRaw(it.payload) } ?: loadEmbedded()
            }
        }

        private suspend fun fetchAndCache(now: Long): List<SaleEvent> {
            val dto = service.getCalendar()
            val events = dto.toDomainEvents()
            // Só persiste se o payload produziu ao menos um evento válido — se o servidor
            // enviar datas malformadas, toDomainEvents() retorna lista vazia e o cache
            // corrompido bloquearia o fallback embedded por 24 h.
            if (events.isNotEmpty()) {
                val payload = json.encodeToString(SaleCalendarDto.serializer(), dto)
                dao.upsert(EventCalendarCacheEntity(CACHE_KEY, payload, now))
            }
            return events
        }

        private fun parseRaw(raw: String): List<SaleEvent>? = runCatching {
            json
                .decodeFromString(SaleCalendarDto.serializer(), raw)
                .toDomainEvents()
        }.onFailure { Timber.w(it, "Cached sale_calendar payload could not be parsed") }
            .getOrNull()

        private suspend fun loadEmbedded(): List<SaleEvent> = withContext(Dispatchers.IO) {
            suspendRunCatching {
                val raw =
                    context.assets
                        .open(EMBEDDED_ASSET)
                        .bufferedReader()
                        .use { it.readText() }
                parseRaw(raw).orEmpty()
            }.onFailure {
                Timber.e(it, "Embedded sale_calendar.json could not be loaded")
            }.getOrDefault(emptyList())
        }
    }
