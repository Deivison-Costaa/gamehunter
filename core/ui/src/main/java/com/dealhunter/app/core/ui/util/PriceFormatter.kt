package com.dealhunter.app.core.ui.util

import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

object PriceFormatter {
    fun format(
        amount: Double,
        currencyCode: String = "BRL",
    ): String {
        if (amount == 0.0) return "GRÁTIS"
        return try {
            val currency = Currency.getInstance(currencyCode)
            val formatter = NumberFormat.getCurrencyInstance(localeForCurrency(currencyCode))
            formatter.currency = currency
            formatter.format(amount)
        } catch (_: Exception) {
            "$currencyCode ${"%.2f".format(amount)}"
        }
    }

    private fun localeForCurrency(currencyCode: String): Locale = when (currencyCode) {
        "BRL" -> Locale("pt", "BR")
        "USD" -> Locale.US
        "EUR" -> Locale.GERMANY
        "GBP" -> Locale.UK
        "CAD" -> Locale.CANADA
        "AUD" -> Locale("en", "AU")
        "JPY" -> Locale.JAPAN
        "RUB" -> Locale("ru", "RU")
        "PLN" -> Locale("pl", "PL")
        "TRY" -> Locale("tr", "TR")
        else -> Locale.US
    }
}
