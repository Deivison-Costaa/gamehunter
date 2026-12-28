package com.dealhunter.app.feature.freegames.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dealhunter.app.core.domain.model.Deal
import com.dealhunter.app.core.domain.model.Game
import com.dealhunter.app.core.domain.model.UiState
import com.dealhunter.app.core.domain.repository.GameRepository
import com.dealhunter.app.core.domain.util.suspendRunCatching
import com.dealhunter.app.core.network.error.toUserMessage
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
class FreeGamesViewModel
    @Inject
    constructor(
        private val gameRepository: GameRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(FreeGamesUiState())
        val uiState: StateFlow<FreeGamesUiState> = _uiState.asStateFlow()

        init {
            loadAll()
        }

        fun onRefresh() = loadAll()

        // Jogos gratuitos são exibidos independentemente do filtro de lojas desativadas:
        // promoções de free-to-keep e giveaways não devem ser ocultadas porque o usuário
        // desabilitou compras pagas em determinada loja.
        private fun loadAll() {
            viewModelScope.launch {
                _uiState.update { it.copy(isRefreshing = true) }

                val allFreeDeferred =
                    async {
                        suspendRunCatching { gameRepository.getFreeGames() }
                    }
                val f2pDeferred =
                    async {
                        suspendRunCatching { gameRepository.getF2PGames() }
                    }

                val allFreeResult = allFreeDeferred.await()
                val f2pResult = f2pDeferred.await()

                val freeGamesState: Pair<UiState<List<Deal>>, UiState<List<Deal>>> =
                    allFreeResult.fold(
                        onSuccess = { allFree ->
                            val epic = allFree.filter { it.storeId == "epic" }
                            val giveaways = allFree.filter { it.storeId != "epic" }
                            UiState.Success(epic) to UiState.Success(giveaways)
                        },
                        onFailure = { e ->
                            Timber.e(e, "getFreeGames failed")
                            val err = UiState.Error(e.toUserMessage())
                            err to err
                        },
                    )

                _uiState.update {
                    it.copy(
                        epicGames = freeGamesState.first,
                        giveaways = freeGamesState.second,
                        f2pGames =
                            f2pResult.fold(
                                onSuccess = { UiState.Success(it) },
                                onFailure = { e ->
                                    Timber.e(e, "getF2PGames failed")
                                    UiState.Error(e.toUserMessage())
                                },
                            ),
                        isRefreshing = false,
                    )
                }
            }
        }
    }
