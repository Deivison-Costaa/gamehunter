package com.dealhunter.app.core.domain.pricing

/**
 * Percentual de desconto de [current] sobre [regular], inteiro de 0 a 100, **truncado** (`floor`)
 * sobre centavos, igual ao `cut` que a ITAD devolve. Uma só regra para o card, o detalhe, o alerta
 * e o compartilhamento: antes, uns truncavam e outros arredondavam, e o mesmo par de preços mostrava
 * -49% num lugar e -50% em outro.
 *
 * Devolve 0 se [regular] não for positivo ou se [current] não for menor que ele.
 */
fun discountPercent(
    current: Double,
    regular: Double,
): Int {
    val regularCents = toCents(regular)
    if (regularCents <= 0L) return 0
    val currentCents = toCents(current).coerceAtLeast(0L)
    if (currentCents >= regularCents) return 0
    return ((regularCents - currentCents) * 100L / regularCents).toInt().coerceIn(0, 100)
}

private fun toCents(value: Double): Long = Math.round(value * 100.0)
