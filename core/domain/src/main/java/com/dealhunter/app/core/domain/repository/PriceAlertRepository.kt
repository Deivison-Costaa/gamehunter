package com.dealhunter.app.core.domain.repository

import com.dealhunter.app.core.domain.model.PriceAlert
import kotlinx.coroutines.flow.Flow

interface PriceAlertRepository {
    fun getAlertForGame(gameId: String): Flow<PriceAlert?>

    fun getAllGameAlerts(): Flow<List<PriceAlert>>

    suspend fun getAllGameAlertsOnce(): List<PriceAlert>

    suspend fun saveGameAlert(alert: PriceAlert)

    suspend fun deleteGameAlert(gameId: String)

    fun getGlobalAlert(): Flow<PriceAlert?>

    suspend fun saveGlobalAlert(alert: PriceAlert)

    suspend fun clearGlobalAlert()

    /** Retorna alerta per-game se existir, senão o global. */
    fun getEffectiveAlert(gameId: String): Flow<PriceAlert?>

    /** Apaga todo o histórico de alertas enviados (reseta o dedup). */
    suspend fun clearAlertLog()
}
