package com.dealhunter.app.core.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import javax.inject.Inject
import javax.inject.Singleton

private val Context.notifPrefsDataStore: DataStore<Preferences>
    by preferencesDataStore(name = "notification_config", corruptionHandler = preferencesCorruptionHandler)

@Singleton
class NotificationConfigDataStore
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        private val dataStore = context.notifPrefsDataStore

        private object Keys {
            val NOTIF_HOUR = intPreferencesKey("notif_hour")
            val NOTIF_MINUTE = intPreferencesKey("notif_minute")
            val NOTIF_MODE = stringPreferencesKey("notif_mode")
            val NOTIF_WEEKDAY = intPreferencesKey("notif_weekday")

            // Chaves de uma configuração de e-mail/WhatsApp que nunca teve tela. A senha SMTP ficava aqui em
            // texto puro; versões antigas podem ter gravado valores, então elas são apagadas no início do app.
            val LEGACY =
                listOf(
                    booleanPreferencesKey("email_enabled"),
                    stringPreferencesKey("email_address"),
                    stringPreferencesKey("email_smtp_host"),
                    intPreferencesKey("email_smtp_port"),
                    stringPreferencesKey("email_smtp_user"),
                    stringPreferencesKey("email_smtp_pass"),
                    booleanPreferencesKey("whatsapp_enabled"),
                    stringPreferencesKey("whatsapp_number"),
                    booleanPreferencesKey("push_enabled"),
                    intPreferencesKey("check_interval_hours"),
                )
        }

        /** Apaga as chaves legadas (inclusive a senha SMTP em texto puro). Idempotente e barata. */
        suspend fun purgeLegacyKeys() {
            dataStore.edit { prefs -> Keys.LEGACY.forEach { prefs.remove(it) } }
        }

        fun getSchedule(): Flow<NotificationSchedule> = dataStore.data.map { prefs ->
            NotificationSchedule(
                hour = prefs[Keys.NOTIF_HOUR] ?: 12,
                minute = prefs[Keys.NOTIF_MINUTE] ?: 0,
                mode =
                    NotificationMode.entries.find { it.name == prefs[Keys.NOTIF_MODE] }
                        ?: NotificationMode.DAILY,
                weekday = prefs[Keys.NOTIF_WEEKDAY]
                    ?.let { runCatching { DayOfWeek.of(it) }.getOrDefault(DayOfWeek.MONDAY) }
                    ?: DayOfWeek.MONDAY,
            )
        }

        suspend fun setSchedule(
            hour: Int,
            minute: Int,
            mode: NotificationMode,
            weekday: DayOfWeek,
        ) {
            dataStore.edit {
                it[Keys.NOTIF_HOUR] = hour
                it[Keys.NOTIF_MINUTE] = minute
                it[Keys.NOTIF_MODE] = mode.name
                it[Keys.NOTIF_WEEKDAY] = weekday.value
            }
        }
    }
