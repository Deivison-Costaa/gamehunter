package com.dealhunter.app.core.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.dealhunter.app.core.domain.model.AlertType
import com.dealhunter.app.core.domain.model.PriceAlert
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

private val Context.priceAlertDataStore: DataStore<Preferences>
    by preferencesDataStore(name = "price_alert_config", corruptionHandler = preferencesCorruptionHandler)

@Singleton
class PriceAlertPreferences
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        private val dataStore = context.priceAlertDataStore

        private object Keys {
            val GLOBAL_ENABLED = booleanPreferencesKey("global_enabled")
            val GLOBAL_ALERT_TYPE = stringPreferencesKey("global_alert_type")
            val GLOBAL_THRESHOLD = doublePreferencesKey("global_threshold")
            val GLOBAL_STORE_IDS = stringPreferencesKey("global_store_ids") // JSON "[1,2,3]"
            val GLOBAL_CREATED_AT = stringPreferencesKey("global_created_at") // epoch ms as string
        }

        fun getGlobalAlert(): Flow<PriceAlert?> = dataStore.data.map { prefs ->
            val enabled = prefs[Keys.GLOBAL_ENABLED] ?: return@map null
            val type = prefs[Keys.GLOBAL_ALERT_TYPE] ?: return@map null
            val threshold = prefs[Keys.GLOBAL_THRESHOLD] ?: return@map null
            val storeIdsJson = prefs[Keys.GLOBAL_STORE_IDS] ?: "[]"
            val createdAt = prefs[Keys.GLOBAL_CREATED_AT]?.toLongOrNull() ?: 0L

            // valueOf lança IllegalArgumentException em valor inválido (corrupção/rollback de versão).
            val alertType = runCatching { AlertType.valueOf(type) }.getOrNull() ?: return@map null
            val storeIds = parseStoreIds(storeIdsJson)
            PriceAlert(
                gameId = "",
                alertType = alertType,
                threshold = threshold,
                storeIds = storeIds,
                isEnabled = enabled,
                createdAt = Instant.ofEpochMilli(createdAt),
            )
        }

        suspend fun saveGlobalAlert(alert: PriceAlert) = dataStore.edit { prefs ->
            prefs[Keys.GLOBAL_ENABLED] = alert.isEnabled
            prefs[Keys.GLOBAL_ALERT_TYPE] = alert.alertType.name
            prefs[Keys.GLOBAL_THRESHOLD] = alert.threshold
            prefs[Keys.GLOBAL_STORE_IDS] = alert.storeIds.joinToString(",", "[", "]")
            prefs[Keys.GLOBAL_CREATED_AT] = alert.createdAt.toEpochMilli().toString()
        }

        suspend fun clearGlobalAlert() = dataStore.edit { prefs ->
            prefs.remove(Keys.GLOBAL_ENABLED)
            prefs.remove(Keys.GLOBAL_ALERT_TYPE)
            prefs.remove(Keys.GLOBAL_THRESHOLD)
            prefs.remove(Keys.GLOBAL_STORE_IDS)
            prefs.remove(Keys.GLOBAL_CREATED_AT)
        }

        private fun parseStoreIds(json: String): List<Int> = json
            .trim('[', ']')
            .split(',')
            .mapNotNull { it.trim().toIntOrNull() }
    }
