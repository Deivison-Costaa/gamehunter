package com.dealhunter.app.core.network.mapper

import com.dealhunter.app.core.domain.model.KeyshopPrice
import com.dealhunter.app.core.network.dto.ggdeals.GgDealsGamePriceDto

object GgDealsMapper {

    fun GgDealsGamePriceDto.toKeyshopPrice(): KeyshopPrice? {
        val p = prices ?: return null
        // Ignorar entradas onde a GG.deals retornou USD mesmo com region=br
        // (ocorre para jogos sem listagem no mercado keyshop brasileiro)
        if (p.currency != "BRL") return null
        val currentKeyshops = p.currentKeyshops?.toDoubleOrNull() ?: return null
        return KeyshopPrice(
            currentPrice = currentKeyshops,
            historicalLow = p.historicalKeyshops?.toDoubleOrNull(),
            currency = "BRL",
            gameUrl = url,
        )
    }
}
