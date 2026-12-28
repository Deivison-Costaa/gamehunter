package com.dealhunter.app.core.data.datastore

/** Resultado da última verificação de alertas de preço. */
enum class AlertRunResult { NONE, OK, PARTIAL, FAILED }

/**
 * Retrato da última verificação de alertas, para o usuário saber se o monitoramento está vivo.
 * Horários em epoch millis; 0 significa "nunca".
 */
data class AlertRunStatus(
    val lastRunAt: Long = 0L,
    val lastSuccessfulRunAt: Long = 0L,
    val result: AlertRunResult = AlertRunResult.NONE,
    val batchesTotal: Int = 0,
    val batchesFailed: Int = 0,
    val failureReason: String? = null,
    val gamesChecked: Int = 0,
    val alertsFound: Int = 0,
)
