package com.dealhunter.app.core.domain.usecase

import com.dealhunter.app.core.domain.model.AlertType
import com.dealhunter.app.core.domain.model.KEYSHOP_STORE_ID
import com.dealhunter.app.core.domain.model.Price
import com.dealhunter.app.core.domain.model.PriceAlert
import com.dealhunter.app.core.domain.pricing.KeyshopStore
import javax.inject.Inject

class CheckPriceAlertsUseCase
    @Inject
    constructor() {
        /**
         * Retorna as [Price]s que atendem ao critério do [alert].
         * Se [alert.storeIds] for vazio, todas as lojas são consideradas.
         */
        operator fun invoke(
            prices: List<Price>,
            alert: PriceAlert,
        ): List<Price> {
            if (!alert.isEnabled) return emptyList()

            val storeFiltered =
                if (alert.storeIds.isEmpty()) {
                    prices
                } else {
                    val includeKeyshop = KEYSHOP_STORE_ID in alert.storeIds
                    val regularIds = alert.storeIds.filter { it != KEYSHOP_STORE_ID }
                    prices.filter { price ->
                        if (price.storeId == KeyshopStore.ID) {
                            includeKeyshop
                        } else {
                            price.storeId.toIntOrNull() in regularIds
                        }
                    }
                }

            return storeFiltered.filter { price ->
                when (alert.alertType) {
                    // Limite <= 0 nunca dispara: alertas gravados por versões antigas (slider começava em 0)
                    // virariam "avisar de qualquer preço" e notificariam todo jogo da lista.
                    AlertType.PERCENTAGE -> alert.threshold >= 1.0 && price.cut >= alert.threshold.toInt()
                    // R$ 0 com desconto de 100% é jogo grátis de verdade e dispara; R$ 0 sem esse corte é
                    // dado ausente da loja e continua ignorado.
                    AlertType.MAX_PRICE -> (price.current > 0 || price.cut == 100) && price.current <= alert.threshold
                }
            }
        }
    }
