package com.dealhunter.app.core.domain.util

private val ONLY_NUMBER_CHARS = Regex("[0-9.,]+")
private val THOUSANDS_ONLY = Regex("\\d{1,3}([.,]\\d{3})+")

/**
 * Lê um valor em reais digitado pelo usuário. Aceita vírgula ou ponto como separador decimal
 * (teclado pt-BR usa vírgula) e separador de milhar: `49,90`, `49.90`, `1.000,00`, `1,000.00`.
 *
 * Devolve `null` se o texto não for um valor válido: vazio, com letras, mais de um separador
 * decimal (`4.9.9`), mais de duas casas decimais que não sejam milhar (`4,9999`) ou valor `<= 0`.
 * Prefixo `R$` é ignorado.
 */
fun parseBrlAmount(text: String): Double? {
    val s = text.trim().removePrefix("R$").trim()
    if (s.isEmpty() || !ONLY_NUMBER_CHARS.matches(s)) return null

    val lastSep = maxOf(s.lastIndexOf('.'), s.lastIndexOf(','))
    val value =
        if (lastSep < 0) {
            s.toDoubleOrNull()
        } else {
            val fraction = s.substring(lastSep + 1)
            val whole = s.substring(0, lastSep)
            when {
                // Só separadores de milhar: "1.000", "1.000.000".
                THOUSANDS_ONLY.matches(s) -> s.filter { it.isDigit() }.toDoubleOrNull()
                fraction.length !in 1..2 -> null
                whole.isEmpty() -> "0.$fraction".toDoubleOrNull()
                whole.all { it.isDigit() } -> "$whole.$fraction".toDoubleOrNull()
                THOUSANDS_ONLY.matches(whole) -> "${whole.filter { it.isDigit() }}.$fraction".toDoubleOrNull()
                else -> null
            }
        }
    return value?.takeIf { it > 0.0 }
}
