package com.dealhunter.app.core.data.network

import com.dealhunter.app.core.data.datastore.ApiKeyDataStore
import com.dealhunter.app.core.network.ApiKeyProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class ApiKeyProviderImpl
    @Inject
    constructor(
        private val apiKeyDataStore: ApiKeyDataStore,
    ) : ApiKeyProvider {
        override suspend fun getItadKey(): String? = safeFirst { apiKeyDataStore.getItadKey().first() }

        override suspend fun getRawgKey(): String? = safeFirst { apiKeyDataStore.getRawgKey().first() }

        override suspend fun getIgdbClientId(): String? = safeFirst { apiKeyDataStore.getIgdbClientId().first() }

        override suspend fun getIgdbClientSecret(): String? = safeFirst { apiKeyDataStore.getIgdbClientSecret().first() }

        override suspend fun getIgdbToken(): String? = safeFirst { apiKeyDataStore.getIgdbToken().first() }

        override suspend fun getGgDealsKey(): String? = safeFirst { apiKeyDataStore.getGgDealsKey().first() }

        override fun getItadKeySync(): String? = apiKeyDataStore.getItadKeySync()

        override fun getIgdbClientIdSync(): String? = apiKeyDataStore.getIgdbClientIdSync()

        override fun getIgdbClientSecretSync(): String? = apiKeyDataStore.getIgdbClientSecretSync()

        override fun getIgdbTokenSync(): String? = apiKeyDataStore.getIgdbTokenSync()

        override fun getGgDealsKeySync(): String? = apiKeyDataStore.getGgDealsKeySync()

        override suspend fun setIgdbToken(token: String) = apiKeyDataStore.updateIgdbToken(token)

        // Rethrows CancellationException to preserve structured concurrency.
        // Catches all other exceptions (IOException, CorruptionException, etc.) from DataStore.
        private suspend fun safeFirst(block: suspend () -> String?): String? =
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
    }
