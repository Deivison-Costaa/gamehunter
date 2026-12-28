package com.dealhunter.app.core.domain.usecase

import com.dealhunter.app.core.domain.model.KeyCheck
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

        /** Testa a chave contra a API sem gravá-la. */
        suspend fun validate(key: String): KeyCheck = apiKeyRepository.validateItadKey(key)
    }
