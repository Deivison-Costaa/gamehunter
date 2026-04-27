package com.dealhunter.app.core.domain.usecase

import androidx.paging.PagingData
import com.dealhunter.app.core.domain.model.Deal
import com.dealhunter.app.core.domain.repository.DealsFilter
import com.dealhunter.app.core.domain.repository.GameRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetDealsUseCase
    @Inject
    constructor(
        private val gameRepository: GameRepository,
    ) {
        operator fun invoke(filter: DealsFilter = DealsFilter()): Flow<PagingData<Deal>> = gameRepository.getDeals(filter)
    }
