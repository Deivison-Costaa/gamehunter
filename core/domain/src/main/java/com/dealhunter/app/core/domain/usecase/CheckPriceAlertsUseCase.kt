package com.dealhunter.app.core.domain.usecase

import com.dealhunter.app.core.domain.model.AlertType
import com.dealhunter.app.core.domain.model.Price
import com.dealhunter.app.core.domain.model.PriceAlert
import javax.inject.Inject

class CheckPriceAlertsUseCase @Inject constructor() {

    /**
     * Retorna as [Price]s que atendem ao critério do [alert].
     * Se [alert.storeIds] for vazio, todas as lojas são consideradas.
     */
    operator fun invoke(prices: List<Price>, alert: PriceAlert): List<Price> {
        if (!alert.isEnabled) return emptyList()

        val storeFiltered = if (alert.storeIds.isEmpty()) {
            prices
        } else {
            prices.filter { it.storeId.toIntOrNull() in alert.storeIds }
        }

        return storeFiltered.filter { price ->
            when (alert.alertType) {
                AlertType.PERCENTAGE -> price.cut >= alert.threshold.toInt()
                AlertType.MAX_PRICE -> price.current > 0 && price.current <= alert.threshold
            }
        }
    }
}
