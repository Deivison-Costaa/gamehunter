package com.dealhunter.app.feature.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dealhunter.app.core.domain.repository.ApiKeyRepository
import com.dealhunter.app.core.domain.usecase.CheckApiKeyUseCase
import com.dealhunter.app.core.domain.usecase.SaveApiKeyUseCase
import com.dealhunter.app.core.notifications.PriceAlertNotifier
import com.dealhunter.app.core.notifications.PriceAlertScheduler
import com.dealhunter.app.feature.settings.presentation.components.ApiKeyStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val itadKeyStatus: ApiKeyStatus = ApiKeyStatus.UNCONFIGURED,
    val currentItadKey: String = "",
    val showRestartDialog: Boolean = false,
    val savedGamesCount: Int = 0,
    val notificationTestTriggered: Boolean = false,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val saveApiKeyUseCase: SaveApiKeyUseCase,
    private val checkApiKeyUseCase: CheckApiKeyUseCase,
    private val apiKeyRepository: ApiKeyRepository,
    private val priceAlertScheduler: PriceAlertScheduler,
    private val priceAlertNotifier: PriceAlertNotifier,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            apiKeyRepository.getItadKey().collect { key ->
                _uiState.update { state ->
                    state.copy(
                        currentItadKey = key ?: "",
                        itadKeyStatus = if (key.isNullOrBlank()) ApiKeyStatus.UNCONFIGURED
                        else ApiKeyStatus.VALID,
                    )
                }
            }
        }
    }

    fun onSaveItadKey(key: String) {
        viewModelScope.launch {
            val wasConfigured = _uiState.value.itadKeyStatus == ApiKeyStatus.VALID
            saveApiKeyUseCase(key)
            if (wasConfigured) {
                _uiState.update { it.copy(showRestartDialog = true) }
            }
        }
    }

    fun onTestItadKey() {
        viewModelScope.launch {
            _uiState.update { it.copy(itadKeyStatus = ApiKeyStatus.VALIDATING) }
            val isValid = checkApiKeyUseCase.validate(_uiState.value.currentItadKey)
            _uiState.update { it.copy(itadKeyStatus = if (isValid) ApiKeyStatus.VALID else ApiKeyStatus.INVALID) }
        }
    }

    fun onDismissRestartDialog() {
        _uiState.update { it.copy(showRestartDialog = false) }
    }

    fun onConfirmRestart(rebirth: () -> Unit) {
        _uiState.update { it.copy(showRestartDialog = false) }
        rebirth()
    }

    fun onTestPriceAlerts() {
        priceAlertNotifier.notifyTest()
        priceAlertScheduler.runNow()
        _uiState.update { it.copy(notificationTestTriggered = true) }
    }

    fun onDismissNotificationTestFeedback() {
        _uiState.update { it.copy(notificationTestTriggered = false) }
    }
}
