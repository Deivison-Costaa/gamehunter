package com.dealhunter.app.core.data.network

import com.dealhunter.app.core.data.datastore.ApiKeyDataStore
import com.dealhunter.app.core.network.ApiKeyProvider
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class ApiKeyProviderImpl
    @Inject
    constructor(
        private val apiKeyDataStore: ApiKeyDataStore,
    ) : ApiKeyProvider {
        override suspend fun getItadKey(): String? = apiKeyDataStore.getItadKey().first()

        override suspend fun getRawgKey(): String? = apiKeyDataStore.getRawgKey().first()

        override suspend fun getIgdbClientId(): String? = apiKeyDataStore.getIgdbClientId().first()

        override suspend fun getIgdbClientSecret(): String? = apiKeyDataStore.getIgdbClientSecret().first()

        override suspend fun getIgdbToken(): String? = apiKeyDataStore.getIgdbToken().first()

        override suspend fun getSteamApiKey(): String? = apiKeyDataStore.getSteamKey().first()

        override suspend fun getGgDealsKey(): String? = apiKeyDataStore.getGgDealsKey().first()

        override fun getItadKeySync(): String? = apiKeyDataStore.getItadKeySync()

        override fun getIgdbClientIdSync(): String? = apiKeyDataStore.getIgdbClientIdSync()

        override fun getIgdbClientSecretSync(): String? = apiKeyDataStore.getIgdbClientSecretSync()

        override fun getIgdbTokenSync(): String? = apiKeyDataStore.getIgdbTokenSync()

        override fun getGgDealsKeySync(): String? = apiKeyDataStore.getGgDealsKeySync()

        override suspend fun setIgdbToken(token: String) = apiKeyDataStore.updateIgdbToken(token)
    }
