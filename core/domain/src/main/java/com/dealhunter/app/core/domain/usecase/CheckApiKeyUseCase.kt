package com.dealhunter.app.core.domain.usecase

import com.dealhunter.app.core.domain.repository.ApiKeyRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class CheckApiKeyUseCase
    @Inject
    constructor(
        private val apiKeyRepository: ApiKeyRepository,
    ) {
        /** Returns a Flow that emits true when the ITAD key is configured */
        operator fun invoke(): Flow<Boolean> = apiKeyRepository.isItadConfigured()

        /** Validates the key against the API (returns true if valid) */
        suspend fun validate(key: String): Boolean = apiKeyRepository.validateItadKey(key)
    }
