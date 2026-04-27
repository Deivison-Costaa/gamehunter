package com.dealhunter.app.core.network

interface ApiKeyProvider {
    suspend fun getItadKey(): String?

    suspend fun getRawgKey(): String?

    suspend fun getIgdbClientId(): String?

    suspend fun getIgdbToken(): String?

    suspend fun getSteamApiKey(): String?

    suspend fun getGgDealsKey(): String?
}
