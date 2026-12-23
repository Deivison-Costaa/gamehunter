package com.dealhunter.app.core.domain.pricing

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

/** Depois deste tempo o preço guardado na Minha Lista é tratado como "desatualizado" (selo na tela e refresh). */
val PRICE_STALE_THRESHOLD: Duration = 24.hours

/** `true` se o preço nunca foi consultado ([updatedAtMillis] nulo) ou a consulta é mais antiga que [PRICE_STALE_THRESHOLD]. */
fun isPriceStale(
    updatedAtMillis: Long?,
    nowMillis: Long,
): Boolean = updatedAtMillis == null || nowMillis - updatedAtMillis > PRICE_STALE_THRESHOLD.inWholeMilliseconds
