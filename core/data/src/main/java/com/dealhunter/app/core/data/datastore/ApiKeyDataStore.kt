package com.dealhunter.app.core.data.datastore

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.dealhunter.app.core.domain.util.suspendRunCatching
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
        // SharedPreferences criptografado é lazy: a primeira construção dispara
        // I/O de AndroidKeyStore + AES master key (~50-200ms). NUNCA tocar `prefs`
        // diretamente em método chamado da main thread antes do warmup.
        private val prefs: SharedPreferences by lazy { createEncryptedPrefs() }

        @Volatile private var warmedUp: Boolean = false

        // In-memory state flows so observers react immediately to changes.
        private val _itadKey = MutableStateFlow<String?>(null)
        private val _rawgKey = MutableStateFlow<String?>(null)
        private val _igdbClientId = MutableStateFlow<String?>(null)
        private val _igdbClientSecret = MutableStateFlow<String?>(null)
        private val _igdbToken = MutableStateFlow<String?>(null)
        private val _ggDealsKey = MutableStateFlow<String?>(null)

        private val _secureStorageAvailable = MutableStateFlow(true)

        /** `false` quando o armazenamento cifrado não abriu e as chaves valem só até fechar o app. */
        val secureStorageAvailable: Flow<Boolean> = _secureStorageAvailable.asStateFlow()

        /**
         * Carrega valores criptografados em memória. Deve ser chamado o quanto antes
         * (ex: `DealHunterApp.onCreate`) a partir de coroutine em `Dispatchers.IO`.
         * É idempotente — múltiplas chamadas são seguras.
         */
        suspend fun warmup() = withContext(Dispatchers.IO) {
            if (warmedUp) return@withContext
            suspendRunCatching {
                _itadKey.value = prefs.getString(KEY_ITAD, null)
                _rawgKey.value = prefs.getString(KEY_RAWG, null)
                _igdbClientId.value = prefs.getString(KEY_IGDB_CLIENT_ID, null)
                _igdbClientSecret.value = prefs.getString(KEY_IGDB_CLIENT_SECRET, null)
                _igdbToken.value = prefs.getString(KEY_IGDB_TOKEN, null)
                _ggDealsKey.value = prefs.getString(KEY_GG_DEALS, null)
                warmedUp = true
            }.onFailure { Timber.e(it, "ApiKeyDataStore.warmup falhou") }
        }

        fun getItadKey(): Flow<String?> = _itadKey.asStateFlow()

        fun getRawgKey(): Flow<String?> = _rawgKey.asStateFlow()

        fun getIgdbClientId(): Flow<String?> = _igdbClientId.asStateFlow()

        fun getIgdbClientSecret(): Flow<String?> = _igdbClientSecret.asStateFlow()

        fun getIgdbToken(): Flow<String?> = _igdbToken.asStateFlow()

        fun getGgDealsKey(): Flow<String?> = _ggDealsKey.asStateFlow()

        // Snapshot síncrono para uso em interceptors HTTP (thread OkHttp dispatcher).
        // Se warmup() ainda não completou (cold-start race), lê diretamente do prefs —
        // a lazy initialization de prefs é thread-safe (LazyThreadSafetyMode.SYNCHRONIZED)
        // e o custo de ~50-200ms do AndroidKeyStore é pago na thread HTTP, não na main.
        fun getItadKeySync(): String? = _itadKey.value ?: prefs.getString(KEY_ITAD, null)

        fun getRawgKeySync(): String? = _rawgKey.value ?: prefs.getString(KEY_RAWG, null)

        fun getIgdbClientIdSync(): String? = _igdbClientId.value ?: prefs.getString(KEY_IGDB_CLIENT_ID, null)

        fun getIgdbClientSecretSync(): String? = _igdbClientSecret.value ?: prefs.getString(KEY_IGDB_CLIENT_SECRET, null)

        fun getIgdbTokenSync(): String? = _igdbToken.value ?: prefs.getString(KEY_IGDB_TOKEN, null)

        fun getGgDealsKeySync(): String? = _ggDealsKey.value ?: prefs.getString(KEY_GG_DEALS, null)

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
            clientSecret: String? = null,
        ) = withContext(Dispatchers.IO) {
            prefs
                .edit()
                .putString(KEY_IGDB_CLIENT_ID, clientId)
                .putString(KEY_IGDB_TOKEN, token)
                .apply {
                    if (clientSecret != null) putString(KEY_IGDB_CLIENT_SECRET, clientSecret)
                }.apply()
            _igdbClientId.value = clientId
            _igdbToken.value = token
            if (clientSecret != null) _igdbClientSecret.value = clientSecret
        }

        // Atualiza somente o token (usado após refresh OAuth bem-sucedido).
        suspend fun updateIgdbToken(token: String) = withContext(Dispatchers.IO) {
            prefs.edit().putString(KEY_IGDB_TOKEN, token).apply()
            _igdbToken.value = token
        }

        suspend fun saveGgDealsKey(key: String) = withContext(Dispatchers.IO) {
            prefs.edit().putString(KEY_GG_DEALS, key).apply()
            _ggDealsKey.value = key
        }

        suspend fun clearGgDealsKey() = withContext(Dispatchers.IO) {
            prefs.edit().remove(KEY_GG_DEALS).apply()
            _ggDealsKey.value = null
        }

        private fun createEncryptedPrefs(): SharedPreferences {
            val opened =
                EncryptedPrefsOpener(
                    build = ::buildEncryptedPrefs,
                    deleteStored = ::deleteStoredPrefs,
                ).open()
            _secureStorageAvailable.value = opened.encrypted
            if (opened.encrypted) {
                migrateLegacyPlainPrefs(opened.prefs)
            } else {
                Timber.e("ApiKeyDataStore: armazenamento cifrado indisponível, chaves só em memória nesta sessão")
            }
            return opened.prefs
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

        private fun deleteStoredPrefs() {
            try {
                context.deleteSharedPreferences(PREFS_FILE_NAME)
            } catch (_: Exception) {
                java.io.File(context.filesDir.parent, "shared_prefs/$PREFS_FILE_NAME.xml").delete()
            }
        }

        /**
         * Versões antigas gravavam as chaves em texto puro (`*_plain`) quando a cifra falhava.
         * Agora que o armazenamento cifrado abriu, leva as chaves para ele e apaga o arquivo antigo.
         */
        private fun migrateLegacyPlainPrefs(encrypted: SharedPreferences) {
            val plainName = PREFS_FILE_NAME + "_plain"
            val plainFile = java.io.File(context.filesDir.parent, "shared_prefs/$plainName.xml")
            if (!plainFile.exists()) return
            runCatching {
                migratePlainPrefs(context.getSharedPreferences(plainName, Context.MODE_PRIVATE), encrypted)
                context.deleteSharedPreferences(plainName)
            }.onFailure { Timber.e(it, "ApiKeyDataStore: falha ao migrar chaves do arquivo antigo") }
        }

        private companion object {
            const val PREFS_FILE_NAME = "dealhunter_api_keys"
            const val KEY_ITAD = "itad_key"
            const val KEY_RAWG = "rawg_key"
            const val KEY_IGDB_CLIENT_ID = "igdb_client_id"
            const val KEY_IGDB_CLIENT_SECRET = "igdb_client_secret"
            const val KEY_IGDB_TOKEN = "igdb_token"
            const val KEY_GG_DEALS = "gg_deals_key"
        }
    }
