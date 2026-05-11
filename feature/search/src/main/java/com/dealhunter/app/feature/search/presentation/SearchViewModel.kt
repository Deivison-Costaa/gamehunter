package com.dealhunter.app.feature.search.presentation

import androidx.lifecycle.SavedStateHandle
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.mapNotNull
import javax.inject.Inject

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class SearchViewModel
    @Inject
    constructor(
        private val savedStateHandle: SavedStateHandle,
        private val searchGamesUseCase: SearchGamesUseCase,
    ) : ViewModel() {
        // A query é persistida no SavedStateHandle para sobreviver a process death.
        val query: StateFlow<String> = savedStateHandle.getStateFlow("query", "")

        // _hasUserInteracted impede que a query restaurada do SavedStateHandle após
        // process death dispare automaticamente uma busca ITAD não solicitada.
        // Usamos combine() em vez de filter { snapshot } para que a emissão seja reavaliada
        // quando _hasUserInteracted muda — filter(snapshot) perderia a query restaurada
        // caso o usuário quisesse re-buscar exatamente o mesmo texto.
        private val _hasUserInteracted = MutableStateFlow(false)
        val hasUserInteracted: StateFlow<Boolean> = _hasUserInteracted.asStateFlow()

        val results: Flow<PagingData<Game>> =
            combine(query, _hasUserInteracted) { q, interacted -> if (interacted) q else null }
                .mapNotNull { it }
                .debounce(400)
                .flatMapLatest { q ->
                    if (q.isBlank()) {
                        flowOf(PagingData.empty())
                    } else {
                        searchGamesUseCase(q)
                    }
                }.cachedIn(viewModelScope)

        fun onQueryChange(query: String) {
            _hasUserInteracted.value = true
            savedStateHandle["query"] = query
        }

        fun onClearQuery() {
            savedStateHandle["query"] = ""
        }
    }
