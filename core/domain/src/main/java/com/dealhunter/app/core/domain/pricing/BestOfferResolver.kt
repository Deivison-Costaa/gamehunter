package com.dealhunter.app.core.domain.pricing

import com.dealhunter.app.core.domain.model.AllTimeLow
import com.dealhunter.app.core.domain.model.KeyshopPrice
import com.dealhunter.app.core.domain.model.Price

data class BestOffer(
    val currentPrice: Double,
    val regularPrice: Double?,
    val currency: String,
    val storeName: String,
    val url: String,
    val cut: Int,
    val isHistoricalLow: Boolean,
)

fun resolveBestOffer(
    prices: List<Price>,
    keyshopPrice: KeyshopPrice?,
    ignoreKeyshopFromBestPrice: Boolean,
    allTimeLow: AllTimeLow?,
): BestOffer? {
    val cheapest = prices.minByOrNull { it.current }
    val keyshopCurrencyCompatible =
        cheapest == null ||
            keyshopPrice?.currency == null ||
            keyshopPrice.currency == cheapest.currency
    val useKeyshop =
        keyshopPrice != null &&
            !ignoreKeyshopFromBestPrice &&
            keyshopCurrencyCompatible &&
            (cheapest == null || keyshopPrice.currentPrice < cheapest.current)

    return when {
        useKeyshop -> {
            val regular = cheapest?.regular
            val cut =
                if (regular != null && regular > 0) {
                    ((1.0 - keyshopPrice.currentPrice / regular) * 100).toInt().coerceAtLeast(0)
                } else {
                    0
                }
            val isAtl = keyshopPrice.historicalLow?.let { keyshopPrice.currentPrice <= it } == true
            BestOffer(
                currentPrice = keyshopPrice.currentPrice,
                regularPrice = regular,
                currency = keyshopPrice.currency,
                storeName = "Keyshop",
                url = keyshopPrice.gameUrl,
                cut = cut,
                isHistoricalLow = isAtl,
            )
        }
        cheapest != null -> {
            val isAtl =
                cheapest.flag == "H" ||
                    cheapest.flag == "N" ||
                    (allTimeLow != null && cheapest.current <= allTimeLow.price)
            BestOffer(
                currentPrice = cheapest.current,
                regularPrice = cheapest.regular,
                currency = cheapest.currency,
                storeName = cheapest.storeName,
                url = cheapest.url,
                cut = cheapest.cut,
                isHistoricalLow = isAtl,
            )
        }
        else -> null
    }
}
