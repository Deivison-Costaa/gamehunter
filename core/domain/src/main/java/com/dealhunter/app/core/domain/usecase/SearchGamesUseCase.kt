package com.dealhunter.app.core.domain.usecase

import androidx.paging.PagingData
import com.dealhunter.app.core.domain.model.Game
import com.dealhunter.app.core.domain.repository.GameRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import javax.inject.Inject

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class SearchGamesUseCase
    @Inject
    constructor(
        private val gameRepository: GameRepository,
    ) {
        /** Accepts a flow of query strings (e.g. from a search field) with 300ms debounce */
        operator fun invoke(queryFlow: Flow<String>): Flow<PagingData<Game>> = queryFlow
            .debounce(300)
            .flatMapLatest { query ->
                if (query.isBlank()) {
                    kotlinx.coroutines.flow.flowOf(PagingData.empty())
                } else {
                    gameRepository.searchGames(query)
                }
            }

        /** Single query variant */
        operator fun invoke(query: String): Flow<PagingData<Game>> = if (query.isBlank()) {
            kotlinx.coroutines.flow.flowOf(PagingData.empty())
        } else {
            gameRepository.searchGames(query)
        }
    }
