package com.dealhunter.app.core.domain.repository

import com.dealhunter.app.core.domain.model.KeyCheck
import kotlinx.coroutines.flow.Flow

interface ApiKeyRepository {
    fun isItadConfigured(): Flow<Boolean>

    /** `false` quando as chaves não puderam ser guardadas com segurança e valem só nesta sessão. */
    fun isSecureStorageAvailable(): Flow<Boolean>

    suspend fun validateItadKey(key: String): KeyCheck

    suspend fun saveItadKey(key: String)

    suspend fun clearItadKey()

    suspend fun saveRawgKey(key: String)

    /** [clientSecret] é opcional: com ele o app renova sozinho o token da Twitch quando expira (~60 dias). */
    suspend fun saveIgdbCredentials(
        clientId: String,
        token: String,
        clientSecret: String? = null,
    )

    /** Gera um token de acesso (OAuth Client Credentials) a partir do Client ID e do Secret; `null` se a Twitch recusar. */
    suspend fun generateIgdbToken(
        clientId: String,
        clientSecret: String,
    ): String?

    fun getIgdbClientId(): Flow<String?>

    fun getIgdbToken(): Flow<String?>

    suspend fun validateIgdbCredentials(
        clientId: String,
        token: String,
    ): KeyCheck

    fun getItadKey(): Flow<String?>

    fun getRawgKey(): Flow<String?>

    fun getGgDealsKey(): Flow<String?>

    suspend fun saveGgDealsKey(key: String)

    suspend fun clearGgDealsKey()

    suspend fun validateGgDealsKey(key: String): KeyCheck
}
