package com.dealhunter.app.feature.home.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dealhunter.app.core.domain.model.UiState
import com.dealhunter.app.core.domain.repository.ApiKeyRepository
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

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val gameRepository: GameRepository,
    private val apiKeyRepository: ApiKeyRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        observeApiKeyStatus()
        loadContent()
    }

    private fun observeApiKeyStatus() {
        viewModelScope.launch {
            apiKeyRepository.isItadConfigured().collect { configured ->
                _uiState.update { it.copy(isItadConfigured = configured) }
                if (!configured) {
                    _uiState.update { state ->
                        state.copy(
                            heroDeals = UiState.Locked,
                            newestDeals = UiState.Locked,
                            lowestPriceDeals = UiState.Locked,
                            atlDeals = UiState.Locked,
                        )
                    }
                }
            }
        }
    }

    fun loadContent() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }

            val heroDeferred = async {
                try {
                    UiState.Success(gameRepository.getTopDeals(10))
                } catch (e: Exception) {
                    Timber.e(e, "Failed to load hero deals")
                    UiState.Error(e.message ?: "Erro ao carregar deals")
                }
            }

            val newestDeferred = async {
                try {
                    UiState.Success(gameRepository.getNewestDeals(10))
                } catch (e: Exception) {
                    Timber.e(e, "Failed to load newest deals")
                    UiState.Error(e.message ?: "Erro")
                }
            }

            val lowestPriceDeferred = async {
                try {
                    UiState.Success(gameRepository.getLowestPriceDeals(10))
                } catch (e: Exception) {
                    Timber.e(e, "Failed to load lowest price deals")
                    UiState.Error(e.message ?: "Erro")
                }
            }

            val atlDeferred = async {
                try {
                    UiState.Success(gameRepository.getAllTimeLowDeals(20))
                } catch (e: Exception) {
                    Timber.e(e, "Failed to load ATL deals")
                    UiState.Error(e.message ?: "Erro")
                }
            }

            _uiState.update { state ->
                state.copy(
                    heroDeals = heroDeferred.await(),
                    newestDeals = newestDeferred.await(),
                    lowestPriceDeals = lowestPriceDeferred.await(),
                    atlDeals = atlDeferred.await(),
                    isRefreshing = false,
                )
            }
        }
    }

    fun onRefresh() = loadContent()
}
