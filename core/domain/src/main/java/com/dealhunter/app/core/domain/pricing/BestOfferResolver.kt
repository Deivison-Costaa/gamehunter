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
                    discountPercent(keyshopPrice.currentPrice, regular)
                } else {
                    0
                }
            val isAtl = keyshopPrice.historicalLow?.let { keyshopPrice.currentPrice <= it } == true
            BestOffer(
                currentPrice = keyshopPrice.currentPrice,
                regularPrice = regular,
                currency = keyshopPrice.currency,
                storeName = KeyshopStore.LABEL,
                url = keyshopPrice.gameUrl,
                cut = cut,
                isHistoricalLow = isAtl,
            )
        }
        cheapest != null -> {
            val isAtl =
                cheapest.flag == ItadFlag.HISTORICAL_LOW ||
                    cheapest.flag == ItadFlag.NEW_HISTORICAL_LOW ||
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
