package com.dealhunter.app.core.network.mapper

import com.dealhunter.app.core.domain.model.AllTimeLow
import com.dealhunter.app.core.domain.model.Deal
import com.dealhunter.app.core.domain.model.Price
import com.dealhunter.app.core.domain.model.PriceHistory
import com.dealhunter.app.core.domain.model.Store
import com.dealhunter.app.core.network.dto.itad.ItadDealDto
import com.dealhunter.app.core.network.dto.itad.ItadHistoryLowDto
import com.dealhunter.app.core.network.dto.itad.ItadPriceDto
import com.dealhunter.app.core.network.dto.itad.ItadPriceHistoryEntryDto
import com.dealhunter.app.core.network.dto.itad.ItadShopDto

object ItadMapper {
    fun ItadDealDto.toDomain(): Deal = Deal(
        id = id,
        gameId = id,
        title = title,
        coverUrl = assets?.banner ?: assets?.bannerSquare ?: assets?.boxart,
        salePrice = deal.price.amount,
        normalPrice = deal.regular.amount,
        savings = deal.cut,
        storeName = deal.shop.name,
        storeId = deal.shop.id.toString(),
        dealUrl = deal.url,
        isAllTimeLow = deal.flag == "H",
        isFree = deal.price.amount == 0.0,
        isHotDeal = deal.flag == "N",
        lastChange = parseTimestamp(deal.timestamp),
        currency = deal.price.currency,
        voucher = deal.voucher?.takeIf { it.isNotBlank() },
    )

    fun ItadPriceDto.toPriceList(): List<Price> = deals.map { item ->
        Price(
            current = item.price.amount,
            regular = item.regular.amount,
            cut = item.cut,
            storeName = item.shop.name,
            storeId = item.shop.id.toString(),
            url = item.url,
            drm = item.drm.joinToString(", ") { it.name },
            voucher = item.voucher?.takeIf { it.isNotBlank() },
            currency = item.price.currency,
            flag = item.flag,
        )
    }

    fun ItadHistoryLowDto.toAllTimeLow(): AllTimeLow? {
        val low = low ?: return null
        return AllTimeLow(
            price = low.price.amount,
            date = parseTimestamp(low.timestamp),
            storeName = low.shop.name,
            cut = low.cut,
        )
    }

    /**
     * Mapeia datapoints do `/games/history/v2` filtrando por moeda. A ITAD ocasionalmente
     * devolve histórico em USD para lojas/períodos que não têm cobertura BRL (ex: Humble
     * Store no Cyberpunk 2077), o que produzia comparações catastróficas (USD 20.99 sendo
     * tratado como R$ 20,99 → ATL falso). Aceita só entries cuja moeda bate com a esperada.
     */
    fun List<ItadPriceHistoryEntryDto>.toPriceHistoryList(
        expectedCurrency: String,
    ): List<PriceHistory> = mapNotNull { item ->
        val ts = item.timestamp ?: return@mapNotNull null
        val currencyMatches = item.deal.price.currency
            .equals(expectedCurrency, ignoreCase = true)
        if (!currencyMatches) return@mapNotNull null
        PriceHistory(
            price = item.deal.price.amount,
            date = parseTimestamp(ts),
            storeId = item.shop.id.toString(),
            storeName = item.shop.name,
            cut = item.deal.cut,
        )
    }

    fun ItadShopDto.toDomain(): Store = Store(
        id = id.toString(),
        name = title,
        logoUrl = "",
        color = parseColor(color),
        dealsCount = deals,
    )

    private fun parseTimestamp(timestamp: String?): Long {
        if (timestamp == null) return 0L
        return try {
            java.time.Instant
                .parse(timestamp)
                .toEpochMilli()
        } catch (e: Exception) {
            0L
        }
    }

    private fun parseColor(colorHex: String?): Long {
        if (colorHex == null) return 0xFF00E5C8L
        return try {
            val hex = colorHex.trimStart('#')
            java.lang.Long.parseLong(hex, 16) or 0xFF000000L
        } catch (e: Exception) {
            0xFF00E5C8L
        }
    }
}
