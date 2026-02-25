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
import javax.inject.Inject
import javax.inject.Singleton

private val Context.notifPrefsDataStore: DataStore<Preferences>
    by preferencesDataStore(name = "notification_config")

@Singleton
class NotificationConfigDataStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val dataStore = context.notifPrefsDataStore

    private object Keys {
        val EMAIL_ENABLED = booleanPreferencesKey("email_enabled")
        val EMAIL_ADDRESS = stringPreferencesKey("email_address")
        val EMAIL_SMTP_HOST = stringPreferencesKey("email_smtp_host")
        val EMAIL_SMTP_PORT = intPreferencesKey("email_smtp_port")
        val EMAIL_SMTP_USER = stringPreferencesKey("email_smtp_user")
        val EMAIL_SMTP_PASS = stringPreferencesKey("email_smtp_pass")
        val WHATSAPP_ENABLED = booleanPreferencesKey("whatsapp_enabled")
        val WHATSAPP_NUMBER = stringPreferencesKey("whatsapp_number")
        val PUSH_ENABLED = booleanPreferencesKey("push_enabled")
        val CHECK_INTERVAL_HOURS = intPreferencesKey("check_interval_hours")
    }

    fun isEmailEnabled(): Flow<Boolean> = dataStore.data.map { it[Keys.EMAIL_ENABLED] ?: false }
    fun getEmailAddress(): Flow<String> = dataStore.data.map { it[Keys.EMAIL_ADDRESS] ?: "" }
    fun getSmtpHost(): Flow<String> = dataStore.data.map { it[Keys.EMAIL_SMTP_HOST] ?: "" }
    fun getSmtpPort(): Flow<Int> = dataStore.data.map { it[Keys.EMAIL_SMTP_PORT] ?: 587 }
    fun getSmtpUser(): Flow<String> = dataStore.data.map { it[Keys.EMAIL_SMTP_USER] ?: "" }
    fun getSmtpPass(): Flow<String> = dataStore.data.map { it[Keys.EMAIL_SMTP_PASS] ?: "" }
    fun isWhatsAppEnabled(): Flow<Boolean> = dataStore.data.map { it[Keys.WHATSAPP_ENABLED] ?: false }
    fun getWhatsAppNumber(): Flow<String> = dataStore.data.map { it[Keys.WHATSAPP_NUMBER] ?: "" }
    fun isPushEnabled(): Flow<Boolean> = dataStore.data.map { it[Keys.PUSH_ENABLED] ?: true }
    fun getCheckIntervalHours(): Flow<Int> = dataStore.data.map { it[Keys.CHECK_INTERVAL_HOURS] ?: 6 }

    suspend fun setEmailConfig(
        enabled: Boolean,
        address: String,
        smtpHost: String,
        smtpPort: Int,
        user: String,
        pass: String,
    ) = dataStore.edit {
        it[Keys.EMAIL_ENABLED] = enabled
        it[Keys.EMAIL_ADDRESS] = address
        it[Keys.EMAIL_SMTP_HOST] = smtpHost
        it[Keys.EMAIL_SMTP_PORT] = smtpPort
        it[Keys.EMAIL_SMTP_USER] = user
        it[Keys.EMAIL_SMTP_PASS] = pass
    }

    suspend fun setWhatsAppConfig(enabled: Boolean, number: String) = dataStore.edit {
        it[Keys.WHATSAPP_ENABLED] = enabled
        it[Keys.WHATSAPP_NUMBER] = number
    }

    suspend fun setPushEnabled(enabled: Boolean) =
        dataStore.edit { it[Keys.PUSH_ENABLED] = enabled }

    suspend fun setCheckIntervalHours(hours: Int) =
        dataStore.edit { it[Keys.CHECK_INTERVAL_HOURS] = hours }
}
