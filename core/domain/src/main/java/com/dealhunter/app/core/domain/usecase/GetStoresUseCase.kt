package com.dealhunter.app.core.domain.usecase

import com.dealhunter.app.core.domain.model.Store
import com.dealhunter.app.core.domain.repository.GameRepository
import javax.inject.Inject

class GetStoresUseCase
    @Inject
    constructor(
        private val gameRepository: GameRepository,
    ) {
        suspend operator fun invoke(): List<Store> = gameRepository.getStores()
    }
