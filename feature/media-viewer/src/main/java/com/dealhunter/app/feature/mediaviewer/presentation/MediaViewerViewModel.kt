package com.dealhunter.app.feature.mediaviewer.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dealhunter.app.core.domain.model.GameTrailer
import com.dealhunter.app.core.domain.repository.GameRepository
import com.dealhunter.app.core.domain.util.suspendRunCatching
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

sealed interface MediaViewerItem {
    data class Image(
        val url: String,
    ) : MediaViewerItem

    data class Trailer(
        val trailer: GameTrailer,
    ) : MediaViewerItem
}

data class MediaViewerUiState(
    val items: List<MediaViewerItem> = emptyList(),
    val initialIndex: Int = 0,
    val isLoading: Boolean = true,
)

@HiltViewModel
class MediaViewerViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val gameRepository: GameRepository,
    ) : ViewModel() {
        private val gameId: String = savedStateHandle.get<String>("gameId") ?: ""
        private val mediaIndex: Int = savedStateHandle.get<Int>("mediaIndex") ?: 0

        private val _uiState = MutableStateFlow(MediaViewerUiState())
        val uiState: StateFlow<MediaViewerUiState> = _uiState.asStateFlow()

        init {
            loadMedia()
        }

        private fun loadMedia() {
            if (gameId.isBlank()) {
                _uiState.value = MediaViewerUiState(isLoading = false)
                return
            }
            viewModelScope.launch {
                val game = suspendRunCatching { gameRepository.getGameCachedOnly(gameId) }.getOrNull()
                val trailers = game?.trailers ?: emptyList()
                val screenshots = game?.screenshotUrls ?: emptyList()

                val items: List<MediaViewerItem> =
                    if (trailers.isNotEmpty() || screenshots.isNotEmpty()) {
                        trailers.map { MediaViewerItem.Trailer(it) } +
                            screenshots.map { MediaViewerItem.Image(it) }
                    } else {
                        // Fallback: tenta buscar da API (game pode estar com cache parcial)
                        suspendRunCatching {
                            val title = game?.title ?: ""
                            val steamAppId = game?.steamAppId
                            gameRepository.getGameMedia(gameId, title, steamAppId)
                        }.getOrNull()?.let { media ->
                            media.trailers.map { MediaViewerItem.Trailer(it) } +
                                media.screenshots.map { MediaViewerItem.Image(it) }
                        } ?: emptyList()
                    }

                val safeIndex = mediaIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
                _uiState.value = MediaViewerUiState(
                    items = items,
                    initialIndex = safeIndex,
                    isLoading = false,
                )
                Timber.d("MediaViewerViewModel: gameId=%s items=%d initialIndex=%d", gameId, items.size, safeIndex)
            }
        }
    }
