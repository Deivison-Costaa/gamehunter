package com.dealhunter.app.core.data.repository

import com.dealhunter.app.core.data.datastore.ApiKeyDataStore
import com.dealhunter.app.core.domain.repository.ApiKeyRepository
import com.dealhunter.app.core.network.service.ItadApiService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ApiKeyRepositoryImpl @Inject constructor(
    private val apiKeyDataStore: ApiKeyDataStore,
    private val itadApiService: ItadApiService,
) : ApiKeyRepository {

    override fun isItadConfigured(): Flow<Boolean> =
        apiKeyDataStore.getItadKey().map { !it.isNullOrBlank() }

    override suspend fun validateItadKey(key: String): Boolean {
        // The ApiKeyInterceptor reads the key from DataStore, so we temporarily swap
        // the stored key to validate the candidate key directly against the API.
        val previousKey = apiKeyDataStore.getItadKey().first()
        apiKeyDataStore.saveItadKey(key)
        return try {
            itadApiService.searchGames("a", results = 1)
            true
        } catch (e: Exception) {
            Timber.w(e, "ITAD key validation failed for provided key")
            // Restore previous key so we don't overwrite a working key with an invalid one
            if (previousKey != null) apiKeyDataStore.saveItadKey(previousKey) else apiKeyDataStore.clearItadKey()
            false
        }
    }

    override suspend fun saveItadKey(key: String) = apiKeyDataStore.saveItadKey(key)
    override suspend fun clearItadKey() = apiKeyDataStore.clearItadKey()
    override suspend fun saveRawgKey(key: String) = apiKeyDataStore.saveRawgKey(key)
    override suspend fun saveIgdbCredentials(clientId: String, token: String) =
        apiKeyDataStore.saveIgdbCredentials(clientId, token)

    override suspend fun saveSteamKey(key: String) = apiKeyDataStore.saveSteamKey(key)

    override fun getItadKey(): Flow<String?> = apiKeyDataStore.getItadKey()
    override fun getRawgKey(): Flow<String?> = apiKeyDataStore.getRawgKey()
}
