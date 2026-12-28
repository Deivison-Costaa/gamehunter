package com.dealhunter.app.core.notifications

import com.dealhunter.app.core.data.datastore.AlertRunResult
import com.dealhunter.app.core.data.datastore.AlertRunStatus
import com.dealhunter.app.core.data.datastore.AlertRunStatusStore
import java.time.Clock
import javax.inject.Inject

/** Registra no [AlertRunStatusStore] o que aconteceu em cada execução da verificação de alertas. */
class AlertRunRecorder
    @Inject
    constructor(
        private val store: AlertRunStatusStore,
        private val clock: Clock,
    ) {
        suspend fun record(
            report: RunReport,
            decision: RunDecision,
        ) {
            val now = clock.millis()
            val previous = store.getStatusOnce()
            store.save(
                AlertRunStatus(
                    lastRunAt = now,
                    lastSuccessfulRunAt = if (decision == RunDecision.SUCCESS) now else previous.lastSuccessfulRunAt,
                    result =
                        when (decision) {
                            RunDecision.SUCCESS -> AlertRunResult.OK
                            RunDecision.RETRY -> AlertRunResult.PARTIAL
                            RunDecision.FAILURE -> AlertRunResult.FAILED
                        },
                    batchesTotal = report.batchesTotal,
                    batchesFailed = report.batchesFailed,
                    failureReason = report.failureReason().takeIf { report.hasFailures },
                    gamesChecked = report.gamesChecked,
                    alertsFound = report.alertsFound,
                ),
            )
        }

        /** Falha que impediu a verificação de terminar (exceção, teto de tentativas). */
        suspend fun recordFailure(reason: String) {
            val previous = store.getStatusOnce()
            store.save(
                previous.copy(
                    lastRunAt = clock.millis(),
                    result = AlertRunResult.FAILED,
                    failureReason = reason,
                ),
            )
        }
    }
