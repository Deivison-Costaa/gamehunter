package com.dealhunter.app.feature.freegames.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dealhunter.app.core.domain.model.Deal
import com.dealhunter.app.core.domain.model.Game
import com.dealhunter.app.core.domain.model.UiState
import com.dealhunter.app.core.domain.repository.GameRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

data class FreeGamesUiState(
    val epicGames: UiState<List<Deal>> = UiState.Loading,
    val giveaways: UiState<List<Deal>> = UiState.Loading,
    val f2pGames: UiState<List<Game>> = UiState.Loading,
    val isRefreshing: Boolean = false,
)

@HiltViewModel
class FreeGamesViewModel @Inject constructor(
    private val gameRepository: GameRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(FreeGamesUiState())
    val uiState: StateFlow<FreeGamesUiState> = _uiState.asStateFlow()

    init { loadAll() }

    fun onRefresh() = loadAll()

    private fun loadAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }

            // getFreeGames() returns Epic + GamerPower mixed; split by source
            val allFreeDeferred = async {
                runCatching { gameRepository.getFreeGames() }.getOrElse {
                    Timber.e(it, "getFreeGames failed"); emptyList()
                }
            }
            val f2pDeferred = async {
                runCatching { gameRepository.getF2PGames() }.getOrElse {
                    Timber.e(it, "getF2PGames failed"); emptyList()
                }
            }

            val allFree = allFreeDeferred.await()
            // Epic games have storeId == "epic" set by EpicMapper
            val epic = allFree.filter { it.storeId == "epic" }
            val giveaways = allFree.filter { it.storeId != "epic" }

            _uiState.update {
                it.copy(
                    epicGames = if (epic.isNotEmpty()) UiState.Success(epic) else UiState.Success(emptyList()),
                    giveaways = if (giveaways.isNotEmpty()) UiState.Success(giveaways) else UiState.Success(emptyList()),
                    f2pGames = UiState.Success(f2pDeferred.await()),
                    isRefreshing = false,
                )
            }
        }
    }
}
