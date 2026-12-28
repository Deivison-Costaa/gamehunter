package com.dealhunter.app.core.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.alertRunStatusDataStore: DataStore<Preferences>
    by preferencesDataStore(name = "alert_run_status", corruptionHandler = preferencesCorruptionHandler)

/** Guarda o resultado da última verificação de alertas de preço. */
@Singleton
class AlertRunStatusStore
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        private val dataStore = context.alertRunStatusDataStore

        private object Keys {
            val LAST_RUN_AT = longPreferencesKey("last_run_at")
            val LAST_SUCCESSFUL_RUN_AT = longPreferencesKey("last_successful_run_at")
            val RESULT = stringPreferencesKey("result")
            val BATCHES_TOTAL = intPreferencesKey("batches_total")
            val BATCHES_FAILED = intPreferencesKey("batches_failed")
            val FAILURE_REASON = stringPreferencesKey("failure_reason")
            val GAMES_CHECKED = intPreferencesKey("games_checked")
            val ALERTS_FOUND = intPreferencesKey("alerts_found")
        }

        fun getStatus(): Flow<AlertRunStatus> = dataStore.data.map { prefs ->
            AlertRunStatus(
                lastRunAt = prefs[Keys.LAST_RUN_AT] ?: 0L,
                lastSuccessfulRunAt = prefs[Keys.LAST_SUCCESSFUL_RUN_AT] ?: 0L,
                result = AlertRunResult.entries.find { it.name == prefs[Keys.RESULT] } ?: AlertRunResult.NONE,
                batchesTotal = prefs[Keys.BATCHES_TOTAL] ?: 0,
                batchesFailed = prefs[Keys.BATCHES_FAILED] ?: 0,
                failureReason = prefs[Keys.FAILURE_REASON],
                gamesChecked = prefs[Keys.GAMES_CHECKED] ?: 0,
                alertsFound = prefs[Keys.ALERTS_FOUND] ?: 0,
            )
        }

        suspend fun getStatusOnce(): AlertRunStatus = getStatus().first()

        suspend fun save(status: AlertRunStatus) {
            dataStore.edit { prefs ->
                prefs[Keys.LAST_RUN_AT] = status.lastRunAt
                prefs[Keys.LAST_SUCCESSFUL_RUN_AT] = status.lastSuccessfulRunAt
                prefs[Keys.RESULT] = status.result.name
                prefs[Keys.BATCHES_TOTAL] = status.batchesTotal
                prefs[Keys.BATCHES_FAILED] = status.batchesFailed
                prefs[Keys.GAMES_CHECKED] = status.gamesChecked
                prefs[Keys.ALERTS_FOUND] = status.alertsFound
                status.failureReason?.let { prefs[Keys.FAILURE_REASON] = it } ?: prefs.remove(Keys.FAILURE_REASON)
            }
        }
    }
