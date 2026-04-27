package com.dealhunter.app.feature.search.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.dealhunter.app.core.domain.model.Game
import com.dealhunter.app.core.domain.usecase.SearchGamesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class SearchViewModel
    @Inject
    constructor(
        private val searchGamesUseCase: SearchGamesUseCase,
    ) : ViewModel() {
        private val _query = MutableStateFlow("")
        val query: StateFlow<String> = _query.asStateFlow()

        val results: Flow<PagingData<Game>> =
            _query
                .debounce(400)
                .flatMapLatest { q ->
                    if (q.isBlank()) {
                        flowOf(PagingData.empty())
                    } else {
                        searchGamesUseCase(q)
                    }
                }.cachedIn(viewModelScope)

        fun onQueryChange(query: String) {
            _query.value = query
        }

        fun onClearQuery() {
            _query.value = ""
        }
    }
