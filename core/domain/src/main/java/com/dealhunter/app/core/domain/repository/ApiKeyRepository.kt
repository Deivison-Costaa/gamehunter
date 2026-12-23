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

    suspend fun saveIgdbCredentials(
        clientId: String,
        token: String,
    )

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
