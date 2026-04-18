package com.dealhunter.app.core.domain.model

import androidx.compose.runtime.Immutable
import java.time.Instant

enum class AlertType { PERCENTAGE, MAX_PRICE }

/** ID sentinela usado em [PriceAlert.storeIds] para representar keyshops (GG.deals). */
const val KEYSHOP_STORE_ID = -1

@Immutable
data class PriceAlert(
    val gameId: String,        // "" = alerta global
    val alertType: AlertType,
    val threshold: Double,     // % (ex: 50.0) ou R$ (ex: 30.0)
    val storeIds: List<Int>,   // vazio = todas as lojas
    val isEnabled: Boolean,
    val createdAt: Instant,
)
