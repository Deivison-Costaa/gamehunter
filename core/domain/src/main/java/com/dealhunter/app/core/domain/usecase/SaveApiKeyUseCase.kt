package com.dealhunter.app.core.domain.usecase

import com.dealhunter.app.core.domain.repository.ApiKeyRepository
import javax.inject.Inject

class SaveApiKeyUseCase
    @Inject
    constructor(
        private val apiKeyRepository: ApiKeyRepository,
    ) {
        suspend operator fun invoke(itadKey: String) {
            apiKeyRepository.saveItadKey(itadKey)
        }

        suspend fun saveRawgKey(key: String) = apiKeyRepository.saveRawgKey(key)

        suspend fun saveIgdbCredentials(
            clientId: String,
            token: String,
            clientSecret: String? = null,
        ) = apiKeyRepository.saveIgdbCredentials(clientId, token, clientSecret)
    }
