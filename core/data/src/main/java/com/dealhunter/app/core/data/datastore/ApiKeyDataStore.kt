package com.dealhunter.app.core.data.datastore

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ApiKeyDataStore
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        private val prefs: SharedPreferences by lazy { createEncryptedPrefs() }

        // In-memory state flows so observers react immediately to changes
        private val _itadKey = MutableStateFlow<String?>(null)
        private val _rawgKey = MutableStateFlow<String?>(null)
        private val _igdbClientId = MutableStateFlow<String?>(null)
        private val _igdbToken = MutableStateFlow<String?>(null)
        private val _steamKey = MutableStateFlow<String?>(null)
        private val _ggDealsKey = MutableStateFlow<String?>(null)

        init {
            // Load initial values
            _itadKey.value = prefs.getString(KEY_ITAD, null)
            _rawgKey.value = prefs.getString(KEY_RAWG, null)
            _igdbClientId.value = prefs.getString(KEY_IGDB_CLIENT_ID, null)
            _igdbToken.value = prefs.getString(KEY_IGDB_TOKEN, null)
            _steamKey.value = prefs.getString(KEY_STEAM, null)
            _ggDealsKey.value = prefs.getString(KEY_GG_DEALS, null)
        }

        fun getItadKey(): Flow<String?> = _itadKey.asStateFlow()

        fun getRawgKey(): Flow<String?> = _rawgKey.asStateFlow()

        fun getIgdbClientId(): Flow<String?> = _igdbClientId.asStateFlow()

        fun getIgdbToken(): Flow<String?> = _igdbToken.asStateFlow()

        fun getSteamKey(): Flow<String?> = _steamKey.asStateFlow()

        fun getGgDealsKey(): Flow<String?> = _ggDealsKey.asStateFlow()

        suspend fun saveItadKey(key: String) = withContext(Dispatchers.IO) {
            prefs.edit().putString(KEY_ITAD, key).apply()
            _itadKey.value = key
        }

        suspend fun clearItadKey() = withContext(Dispatchers.IO) {
            prefs.edit().remove(KEY_ITAD).apply()
            _itadKey.value = null
        }

        suspend fun saveRawgKey(key: String) = withContext(Dispatchers.IO) {
            prefs.edit().putString(KEY_RAWG, key).apply()
            _rawgKey.value = key
        }

        suspend fun saveIgdbCredentials(
            clientId: String,
            token: String,
        ) = withContext(Dispatchers.IO) {
            prefs
                .edit()
                .putString(KEY_IGDB_CLIENT_ID, clientId)
                .putString(KEY_IGDB_TOKEN, token)
                .apply()
            _igdbClientId.value = clientId
            _igdbToken.value = token
        }

        suspend fun saveSteamKey(key: String) = withContext(Dispatchers.IO) {
            prefs.edit().putString(KEY_STEAM, key).apply()
            _steamKey.value = key
        }

        suspend fun saveGgDealsKey(key: String) = withContext(Dispatchers.IO) {
            prefs.edit().putString(KEY_GG_DEALS, key).apply()
            _ggDealsKey.value = key
        }

        suspend fun clearGgDealsKey() = withContext(Dispatchers.IO) {
            prefs.edit().remove(KEY_GG_DEALS).apply()
            _ggDealsKey.value = null
        }

        private fun createEncryptedPrefs(): SharedPreferences = try {
            buildEncryptedPrefs()
        } catch (e: Exception) {
            Timber.e(e, "EncryptedSharedPreferences corrupted, attempting recovery")
            recoverEncryptedPrefs()
        }

        private fun buildEncryptedPrefs(): SharedPreferences {
            val masterKey =
                MasterKey
                    .Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build()
            return EncryptedSharedPreferences.create(
                context,
                PREFS_FILE_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            )
        }

        private fun recoverEncryptedPrefs(): SharedPreferences {
            try {
                context.deleteSharedPreferences(PREFS_FILE_NAME)
            } catch (_: Exception) {
                val prefsFile = java.io.File(context.filesDir.parent, "shared_prefs/$PREFS_FILE_NAME.xml")
                prefsFile.delete()
            }
            return try {
                buildEncryptedPrefs()
            } catch (e: Exception) {
                Timber.e(e, "EncryptedSharedPreferences recovery failed, falling back to plain prefs")
                context.getSharedPreferences(PREFS_FILE_NAME + "_plain", Context.MODE_PRIVATE)
            }
        }

        private companion object {
            const val PREFS_FILE_NAME = "dealhunter_api_keys"
            const val KEY_ITAD = "itad_key"
            const val KEY_RAWG = "rawg_key"
            const val KEY_IGDB_CLIENT_ID = "igdb_client_id"
            const val KEY_IGDB_TOKEN = "igdb_token"
            const val KEY_STEAM = "steam_key"
            const val KEY_GG_DEALS = "gg_deals_key"
        }
    }
