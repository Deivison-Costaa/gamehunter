package com.dealhunter.app.core.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class Price(
    val current: Double,
    val regular: Double,
    val cut: Int,
    val storeName: String,
    val storeId: String,
    val url: String,
    val drm: String = "",
    val voucher: String? = null, // coupon code if available
    val storeLow: Double? = null, // this store's historical low
    val storeLowCut: Int = 0, // cut at store low
    val currency: String = "BRL",
    val flag: String? = null, // ITAD flag: "H" = historical low, "N" = new historical low
)

@Immutable
data class PriceHistory(
    val price: Double,
    val date: Long,
    val storeId: String,
    val storeName: String = "",
    val cut: Int = 0,
)

@Immutable
data class AllTimeLow(
    val price: Double,
    val date: Long,
    val storeName: String,
    val cut: Int,
    val last1YearLow: WindowLow? = null,
    val last3MonthsLow: WindowLow? = null,
    val regularPrice: Double? = null,
)

/**
 * Menor preço observado em uma janela de tempo. `date`/`storeName` ficam null quando
 * não há ocorrência identificável no `priceHistory` cacheado (ex.: janela cobre período
 * fora dos ~1 ano que o `/games/history/v2` retorna).
 */
@Immutable
data class WindowLow(
    val price: Double,
    val date: Long? = null,
    val storeName: String? = null,
)
