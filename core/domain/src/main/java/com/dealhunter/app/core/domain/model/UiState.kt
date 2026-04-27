package com.dealhunter.app.core.domain.model

import androidx.compose.runtime.Stable
import java.time.Instant

@Stable
sealed class UiState<out T> {
    data object Loading : UiState<Nothing>()

    data class Success<T>(
        val data: T,
    ) : UiState<T>()

    data class Error(
        val message: String,
        val cause: Throwable? = null,
    ) : UiState<Nothing>()

    data object Locked : UiState<Nothing>()

    data object Offline : UiState<Nothing>()

    data class OfflineCached<T>(
        val data: T,
        val cachedAt: Instant,
    ) : UiState<T>()
}
