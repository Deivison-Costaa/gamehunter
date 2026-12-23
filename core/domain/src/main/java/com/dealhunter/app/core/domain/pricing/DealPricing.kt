package com.dealhunter.app.core.domain.pricing

import com.dealhunter.app.core.domain.model.Deal

/** Identidade do canal "keyshop" (GG.deals), que não é uma loja da ITAD. */
object KeyshopStore {
    const val ID = "keyshop"
    const val LABEL = "Keyshop"
}

/** Flags que a ITAD manda em cada oferta. */
object ItadFlag {
    const val HISTORICAL_LOW = "H"
    const val NEW_HISTORICAL_LOW = "N"
    const val STORE_LOW = "S"
}

/**
 * Se o preço keyshop for menor que o da oferta, ele passa a ser o preço e a loja vira "Keyshop";
 * os selos HOT/ATL são zerados porque se referiam à loja oficial (o chamador reavalia depois).
 * O chamador é quem garante que [keyshopPrice] está na mesma moeda da oferta.
 */
fun Deal.withKeyshopOffer(keyshopPrice: Double): Deal {
    if (keyshopPrice >= salePrice) return this
    val newSavings = if (normalPrice > 0) discountPercent(keyshopPrice, normalPrice) else savings
    return copy(
        salePrice = keyshopPrice,
        storeName = KeyshopStore.LABEL,
        savings = newSavings,
        isAllTimeLow = false,
        isHotDeal = false,
    )
}

/**
 * Compara a oferta com o menor preço histórico ([historyLowPrice], na mesma moeda): abaixo dele vira
 * HOT (novo mínimo), igual vira ATL. Não mexe em oferta que já tem selo.
 */
fun Deal.withHistoryLow(historyLowPrice: Double): Deal {
    if (isAllTimeLow || isHotDeal || salePrice > historyLowPrice) return this
    return if (salePrice < historyLowPrice) copy(isHotDeal = true) else copy(isAllTimeLow = true)
}

/** Selos de preço de uma oferta: HOT (novo mínimo histórico) e ATL (igual ao mínimo). Nunca os dois. */
data class DealBadges(
    val isHot: Boolean,
    val isAtl: Boolean,
)

/**
 * Regra única dos selos HOT/ATL. [flags] são as flags da ITAD das ofertas consideradas (vazio quando
 * o preço exibido é de keyshop, que as flags da ITAD não descrevem); [historicalLow] é o mínimo
 * histórico na mesma moeda.
 */
fun dealBadges(
    currentPrice: Double?,
    historicalLow: Double?,
    flags: Collection<String?> = emptyList(),
): DealBadges {
    val belowLow = currentPrice != null && historicalLow != null && currentPrice < historicalLow
    val atLow = currentPrice != null && historicalLow != null && currentPrice == historicalLow
    val isHot = ItadFlag.NEW_HISTORICAL_LOW in flags || belowLow
    val isAtl = !isHot && (ItadFlag.HISTORICAL_LOW in flags || atLow)
    return DealBadges(isHot = isHot, isAtl = isAtl)
}

/**
 * Oferta grátis de verdade: preço zero **e** desconto de 100%. Preço zero sozinho também aparece
 * quando a resposta da ITAD não traz o valor (o DTO assume 0,0), e isso não pode virar "GRÁTIS".
 */
fun isFreeOffer(
    amount: Double,
    cut: Int,
): Boolean = amount == 0.0 && cut == 100
