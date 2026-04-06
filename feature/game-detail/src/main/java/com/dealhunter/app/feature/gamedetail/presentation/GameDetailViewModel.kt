package com.dealhunter.app.feature.gamedetail.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dealhunter.app.core.domain.model.AllTimeLow
import com.dealhunter.app.core.domain.model.Game
import com.dealhunter.app.core.domain.model.GameBundle
import com.dealhunter.app.core.domain.model.GameSubscription
import com.dealhunter.app.core.domain.model.Price
import com.dealhunter.app.core.domain.model.PriceHistory
import com.dealhunter.app.core.domain.model.SavedGame
import com.dealhunter.app.core.domain.repository.GameRepository
import com.dealhunter.app.core.domain.repository.MyListRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.Instant
import javax.inject.Inject

data class GameDetailUiState(
    val isLoading: Boolean = true,
    val game: Game? = null,
    val prices: List<Price> = emptyList(),
    val pricesError: Boolean = false,
    val allTimeLow: AllTimeLow? = null,
    val priceHistory: List<PriceHistory> = emptyList(),
    val screenshots: List<String> = emptyList(),
    val subscriptions: List<GameSubscription> = emptyList(),
    val bundles: List<GameBundle> = emptyList(),
    val error: String? = null,
    val isSaved: Boolean = false,
    val isSaving: Boolean = false,
)

@HiltViewModel
class GameDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val gameRepository: GameRepository,
    private val myListRepository: MyListRepository,
) : ViewModel() {

    private val gameId: String = checkNotNull(savedStateHandle["gameId"])

    private val _uiState = MutableStateFlow(GameDetailUiState())
    val uiState: StateFlow<GameDetailUiState> = _uiState.asStateFlow()

    init {
        loadAll()
        checkIfSaved()
    }

    fun retry() = loadAll()

    private fun checkIfSaved() {
        viewModelScope.launch {
            val saved = runCatching { myListRepository.isGameSaved(gameId) }.getOrDefault(false)
            _uiState.update { it.copy(isSaved = saved) }
        }
    }

    fun toggleSave() {
        val game = _uiState.value.game ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                if (_uiState.value.isSaved) {
                    myListRepository.deleteGame(gameId)
                    _uiState.update { it.copy(isSaved = false, isSaving = false) }
                } else {
                    val savedGame = SavedGame(
                        id = gameId,
                        gameId = gameId,
                        title = game.title,
                        developer = game.developer,
                        description = game.description,
                        coverUrl = game.coverUrl,
                        prices = _uiState.value.prices,
                        allTimeLow = _uiState.value.allTimeLow,
                        criticScore = game.criticScore,
                        criticTier = game.criticTier,
                        savedAt = Instant.now(),
                    )
                    myListRepository.saveMetadata(gameId, savedGame)
                    myListRepository.savePriceSnapshot(gameId, _uiState.value.prices)
                    myListRepository.markAsSaved(gameId, Instant.now())
                    _uiState.update { it.copy(isSaved = true, isSaving = false) }
                }
            } catch (e: Exception) {
                Timber.e(e, "toggleSave failed")
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    private fun loadAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val gameDeferred = async { gameRepository.getGame(gameId) }
                val pricesDeferred = async { runCatching { gameRepository.getGamePrices(gameId) } }
                val atlDeferred = async { gameRepository.getAllTimeLow(gameId) }
                val historyDeferred = async { gameRepository.getPriceHistory(gameId) }
                val subsDeferred = async { runCatching { gameRepository.getSubscriptions(gameId) }.getOrDefault(emptyList()) }
                val bundlesDeferred = async { runCatching { gameRepository.getBundles(gameId) }.getOrDefault(emptyList()) }

                val game = gameDeferred.await()
                val pricesResult = pricesDeferred.await()
                val atl = atlDeferred.await()
                val history = historyDeferred.await()
                val subs = subsDeferred.await()
                val bundles = bundlesDeferred.await()

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        game = game,
                        prices = pricesResult.getOrDefault(emptyList()),
                        pricesError = pricesResult.isFailure,
                        allTimeLow = atl,
                        priceHistory = history,
                        subscriptions = subs,
                        bundles = bundles,
                    )
                }

                // Load screenshots after main data (non-blocking)
                if (game != null) {
                    loadScreenshots(game)
                }
            } catch (e: Exception) {
                Timber.e(e, "GameDetail load failed for id=$gameId")
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "Erro ao carregar") }
            }
        }
    }

    private fun loadScreenshots(game: Game) {
        viewModelScope.launch {
            // Prefer cached screenshotUrls from Room, then try RAWG
            val cached = game.screenshotUrls
            if (cached.isNotEmpty()) {
                _uiState.update { it.copy(screenshots = cached) }
                return@launch
            }
            val fetched = runCatching {
                gameRepository.getGameScreenshots(gameId, game.title)
            }.getOrDefault(emptyList())
            if (fetched.isNotEmpty()) {
                _uiState.update { it.copy(screenshots = fetched) }
            }
        }
    }
}
