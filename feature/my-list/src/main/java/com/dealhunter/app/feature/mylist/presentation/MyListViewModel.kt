package com.dealhunter.app.feature.mylist.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dealhunter.app.core.domain.model.SavedGame
import com.dealhunter.app.core.domain.repository.MyListRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

data class MyListUiState(
    val games: List<SavedGame> = emptyList(),
    val isLoading: Boolean = true,
)

@HiltViewModel
class MyListViewModel @Inject constructor(
    private val myListRepository: MyListRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MyListUiState())
    val uiState: StateFlow<MyListUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            myListRepository.getSavedGames().collect { games ->
                _uiState.update { it.copy(games = games, isLoading = false) }
            }
        }
    }

    fun deleteGame(gameId: String) {
        viewModelScope.launch {
            runCatching { myListRepository.deleteGame(gameId) }
                .onFailure { Timber.e(it, "delete failed for $gameId") }
        }
    }
}
