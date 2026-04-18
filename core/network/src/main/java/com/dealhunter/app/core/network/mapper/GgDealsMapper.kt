package com.dealhunter.app.core.network.mapper

import com.dealhunter.app.core.domain.model.KeyshopPrice
import com.dealhunter.app.core.network.dto.ggdeals.GgDealsGamePriceDto

object GgDealsMapper {

    fun GgDealsGamePriceDto.toKeyshopPrice(): KeyshopPrice? {
        val currentKeyshops = prices?.currentKeyshops?.toDoubleOrNull() ?: return null
        return KeyshopPrice(
            currentPrice = currentKeyshops,
            historicalLow = prices.historicalKeyshops?.toDoubleOrNull(),
            currency = prices.currency,
            gameUrl = url,
        )
    }
}
