package com.dealhunter.app.core.network.util

import timber.log.Timber
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeParseException

/**
 * Converte um carimbo ISO-8601 da ITAD/Steam em epoch millis (UTC), ou `0` se ausente/inválido.
 *
 * Aceita `2026-05-01T10:00:00Z`, `2026-05-01T10:00:00+02:00` (com deslocamento) e data pura
 * `2026-05-01` (meia-noite UTC). `Instant.parse` sozinho falha com deslocamento em versões
 * do Android sem o parser completo de java.time, e o `0` resultante virava "sem data".
 *
 * Quem consome trata `0` como "desconhecido". Entradas não vazias que não puderem ser lidas
 * são registradas com `Timber.w` para o problema aparecer no diagnóstico.
 */
fun parseIsoInstantMillis(raw: String?): Long {
    if (raw.isNullOrBlank()) return 0L
    val texto = raw.trim()
    return try {
        OffsetDateTime.parse(texto).toInstant().toEpochMilli()
    } catch (_: DateTimeParseException) {
        try {
            LocalDate
                .parse(texto)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
        } catch (e: DateTimeParseException) {
            Timber.w(e, "Data ISO-8601 inválida: %s", texto)
            0L
        }
    }
}
