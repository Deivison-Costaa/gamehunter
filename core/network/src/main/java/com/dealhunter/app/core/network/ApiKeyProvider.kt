package com.dealhunter.app.core.network

interface ApiKeyProvider {
    suspend fun getItadKey(): String?

    suspend fun getRawgKey(): String?

    suspend fun getIgdbClientId(): String?

    suspend fun getIgdbClientSecret(): String?

    suspend fun getIgdbToken(): String?

    suspend fun getSteamApiKey(): String?

    suspend fun getGgDealsKey(): String?

    // Snapshots em memória — não suspendem, não bloqueiam. Para uso em interceptors HTTP.
    // Retornam null se o warmup ainda não completou.
    fun getItadKeySync(): String?

    fun getIgdbClientIdSync(): String?

    fun getIgdbClientSecretSync(): String?

    fun getIgdbTokenSync(): String?

    fun getGgDealsKeySync(): String?

    suspend fun setIgdbToken(token: String)
}
