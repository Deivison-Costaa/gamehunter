package com.dealhunter.app.core.domain.repository

import kotlinx.coroutines.flow.Flow

interface ApiKeyRepository {
    fun isItadConfigured(): Flow<Boolean>

    suspend fun validateItadKey(key: String): Boolean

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
    ): Boolean

    suspend fun saveSteamKey(key: String)

    fun getItadKey(): Flow<String?>

    fun getRawgKey(): Flow<String?>

    fun getGgDealsKey(): Flow<String?>

    suspend fun saveGgDealsKey(key: String)

    suspend fun clearGgDealsKey()

    suspend fun validateGgDealsKey(key: String): Boolean
}
