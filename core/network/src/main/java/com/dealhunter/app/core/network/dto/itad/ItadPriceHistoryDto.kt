package com.dealhunter.app.core.network.dto.itad

import kotlinx.serialization.Serializable

/**
 * Item de resposta de `GET /games/history/v2` — array direto de datapoints. A estrutura
 * difere do `ItadDealItemDto` (usado em /deals/v2 e /games/prices/v3): aqui `price/regular/cut`
 * ficam aninhados dentro de `deal`, não no nível raiz. Modelar errado faz o parser produzir
 * silenciosamente valores zero (defaults dos `ItadAmountDto`).
 */
@Serializable
data class ItadPriceHistoryEntryDto(
    val timestamp: String? = null,
    val shop: ItadShopRefDto = ItadShopRefDto(),
    val deal: ItadHistoryDealDto = ItadHistoryDealDto(),
)

@Serializable
data class ItadHistoryDealDto(
    val price: ItadAmountDto = ItadAmountDto(),
    val regular: ItadAmountDto = ItadAmountDto(),
    val cut: Int = 0,
)
