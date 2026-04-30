package com.dealhunter.app.feature.settings.presentation

import android.content.Context
import android.os.PowerManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dealhunter.app.core.data.database.DatabaseCleanup
import com.dealhunter.app.core.data.datastore.NotificationConfigDataStore
import com.dealhunter.app.core.data.datastore.NotificationMode
import com.dealhunter.app.core.data.datastore.UserPreferencesDataStore
import com.dealhunter.app.core.domain.repository.ApiKeyRepository
import com.dealhunter.app.core.domain.repository.MyListRepository
import com.dealhunter.app.core.domain.repository.PriceAlertRepository
import com.dealhunter.app.core.domain.usecase.CheckApiKeyUseCase
import com.dealhunter.app.core.domain.usecase.SaveApiKeyUseCase
import com.dealhunter.app.core.notifications.PriceAlertNotifier
import com.dealhunter.app.core.notifications.PriceAlertScheduler
import com.dealhunter.app.core.notifications.PriceMonitorService
import com.dealhunter.app.feature.settings.presentation.components.ApiKeyStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import javax.inject.Inject

data class SettingsUiState(
    val itadKeyStatus: ApiKeyStatus = ApiKeyStatus.UNCONFIGURED,
    val currentItadKey: String = "",
    val ggDealsKeyStatus: ApiKeyStatus = ApiKeyStatus.UNCONFIGURED,
    val currentGgDealsKey: String = "",
    val igdbStatus: ApiKeyStatus = ApiKeyStatus.UNCONFIGURED,
    val currentIgdbClientId: String = "",
    val currentIgdbToken: String = "",
    val showRestartDialog: Boolean = false,
    val savedGamesCount: Int = 0,
    val priceAlertsCount: Int = 0,
    val databaseSizeBytes: Long = 0L,
    val imageCacheSizeBytes: Long = 0L,
    val isClearingCache: Boolean = false,
    val cacheClearedFeedback: Boolean = false,
    val notificationTestTriggered: Boolean = false,
    val notifHour: Int = 12,
    val notifMinute: Int = 0,
    val notifMode: NotificationMode = NotificationMode.DAILY,
    val notifWeekday: DayOfWeek = DayOfWeek.MONDAY,
    val isBatteryOptimizationDisabled: Boolean = false,
    val isBackgroundMonitoringEnabled: Boolean = true,
    val keyshopEnabled: Boolean = true,
    val hltbEnabled: Boolean = false,
    val protonDbEnabled: Boolean = true,
    val dynamicColorsEnabled: Boolean = false,
    val twitchStreamsEnabled: Boolean = true,
    val steamPlayersEnabled: Boolean = true,
)

@HiltViewModel
class SettingsViewModel
    @Inject
    constructor(
        private val saveApiKeyUseCase: SaveApiKeyUseCase,
        private val checkApiKeyUseCase: CheckApiKeyUseCase,
        private val apiKeyRepository: ApiKeyRepository,
        @ApplicationContext private val appContext: Context,
        private val priceAlertScheduler: PriceAlertScheduler,
        private val priceAlertNotifier: PriceAlertNotifier,
        private val notificationConfigDataStore: NotificationConfigDataStore,
        private val priceAlertRepository: PriceAlertRepository,
        private val myListRepository: MyListRepository,
        private val databaseCleanup: DatabaseCleanup,
        private val userPreferences: UserPreferencesDataStore,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(SettingsUiState())
        val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

        init {
            viewModelScope.launch {
                apiKeyRepository.getItadKey().collect { key ->
                    _uiState.update { state ->
                        state.copy(
                            currentItadKey = key ?: "",
                            itadKeyStatus =
                                if (key.isNullOrBlank()) {
                                    ApiKeyStatus.UNCONFIGURED
                                } else {
                                    ApiKeyStatus.VALID
                                },
                        )
                    }
                }
            }
            viewModelScope.launch {
                apiKeyRepository.getGgDealsKey().collect { key ->
                    _uiState.update { state ->
                        state.copy(
                            currentGgDealsKey = key ?: "",
                            ggDealsKeyStatus =
                                if (key.isNullOrBlank()) {
                                    ApiKeyStatus.UNCONFIGURED
                                } else {
                                    ApiKeyStatus.VALID
                                },
                        )
                    }
                }
            }
            viewModelScope.launch {
                combine(
                    apiKeyRepository.getIgdbClientId(),
                    apiKeyRepository.getIgdbToken(),
                ) { clientId, token -> clientId to token }
                    .collect { (clientId, token) ->
                        _uiState.update { state ->
                            state.copy(
                                currentIgdbClientId = clientId ?: "",
                                currentIgdbToken = token ?: "",
                                // Status fica VALID quando ambos estão preenchidos.
                                // INVALID só aparece após "Testar" rodar e falhar
                                // — preserva o resultado do teste em vez de
                                // sobrescrever com base só na presença dos campos.
                                igdbStatus =
                                    when {
                                        clientId.isNullOrBlank() || token.isNullOrBlank() -> ApiKeyStatus.UNCONFIGURED
                                        state.igdbStatus == ApiKeyStatus.INVALID -> ApiKeyStatus.INVALID
                                        else -> ApiKeyStatus.VALID
                                    },
                            )
                        }
                    }
            }
            viewModelScope.launch {
                myListRepository.getSavedGames().collect { games ->
                    _uiState.update { it.copy(savedGamesCount = games.size) }
                }
            }
            viewModelScope.launch {
                priceAlertRepository.getAllGameAlerts().collect { alerts ->
                    _uiState.update { it.copy(priceAlertsCount = alerts.size) }
                }
            }
            refreshStorageStats()
            refreshBatteryOptimizationStatus()
            viewModelScope.launch {
                notificationConfigDataStore.isPushEnabled().collect { enabled ->
                    _uiState.update { it.copy(isBackgroundMonitoringEnabled = enabled) }
                }
            }
            viewModelScope.launch {
                notificationConfigDataStore.getSchedule().collect { schedule ->
                    _uiState.update {
                        it.copy(
                            notifHour = schedule.hour,
                            notifMinute = schedule.minute,
                            notifMode = schedule.mode,
                            notifWeekday = schedule.weekday,
                        )
                    }
                }
            }
            viewModelScope.launch {
                userPreferences.getKeyshopEnabled().collect { enabled ->
                    _uiState.update { it.copy(keyshopEnabled = enabled) }
                }
            }
            viewModelScope.launch {
                userPreferences.getHltbEnabled().collect { enabled ->
                    _uiState.update { it.copy(hltbEnabled = enabled) }
                }
            }
            viewModelScope.launch {
                userPreferences.getProtonDbEnabled().collect { enabled ->
                    _uiState.update { it.copy(protonDbEnabled = enabled) }
                }
            }
            viewModelScope.launch {
                userPreferences.getDynamicColorsEnabled().collect { enabled ->
                    _uiState.update { it.copy(dynamicColorsEnabled = enabled) }
                }
            }
            viewModelScope.launch {
                userPreferences.getTwitchStreamsEnabled().collect { enabled ->
                    _uiState.update { it.copy(twitchStreamsEnabled = enabled) }
                }
            }
            viewModelScope.launch {
                userPreferences.getSteamPlayersEnabled().collect { enabled ->
                    _uiState.update { it.copy(steamPlayersEnabled = enabled) }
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

        fun onTestItadKey(key: String) {
            viewModelScope.launch {
                _uiState.update { it.copy(itadKeyStatus = ApiKeyStatus.VALIDATING) }
                val isValid = checkApiKeyUseCase.validate(key)
                _uiState.update { it.copy(itadKeyStatus = if (isValid) ApiKeyStatus.VALID else ApiKeyStatus.INVALID) }
            }
        }

        fun onSaveGgDealsKey(key: String) {
            viewModelScope.launch {
                apiKeyRepository.saveGgDealsKey(key)
            }
        }

        fun onTestGgDealsKey(key: String) {
            viewModelScope.launch {
                _uiState.update { it.copy(ggDealsKeyStatus = ApiKeyStatus.VALIDATING) }
                val isValid = apiKeyRepository.validateGgDealsKey(key)
                _uiState.update { it.copy(ggDealsKeyStatus = if (isValid) ApiKeyStatus.VALID else ApiKeyStatus.INVALID) }
            }
        }

        fun onSaveIgdbCredentials(
            clientId: String,
            token: String,
        ) {
            viewModelScope.launch {
                saveApiKeyUseCase.saveIgdbCredentials(clientId, token)
                // Reseta status pra VALID — o flow de credenciais vai sincronizar.
                // Se as credenciais forem inválidas, o usuário descobre via Testar
                // ou via card "Ao vivo no Twitch" não aparecendo (graceful hide).
                _uiState.update { it.copy(igdbStatus = ApiKeyStatus.VALID) }
            }
        }

        fun onTestIgdbCredentials(
            clientId: String,
            token: String,
        ) {
            viewModelScope.launch {
                _uiState.update { it.copy(igdbStatus = ApiKeyStatus.VALIDATING) }
                val isValid = apiKeyRepository.validateIgdbCredentials(clientId, token)
                _uiState.update { it.copy(igdbStatus = if (isValid) ApiKeyStatus.VALID else ApiKeyStatus.INVALID) }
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

        fun onClearCache() {
            if (_uiState.value.isClearingCache) return
            viewModelScope.launch {
                _uiState.update { it.copy(isClearingCache = true) }
                databaseCleanup.clearCache()
                refreshStorageStats()
                _uiState.update { it.copy(isClearingCache = false, cacheClearedFeedback = true) }
            }
        }

        fun onDismissCacheClearedFeedback() {
            _uiState.update { it.copy(cacheClearedFeedback = false) }
        }

        private fun refreshStorageStats() {
            viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                val dbSize = databaseCleanup.getDatabaseSizeBytes()
                val imgSize = databaseCleanup.getImageCacheSizeBytes()
                _uiState.update { it.copy(databaseSizeBytes = dbSize, imageCacheSizeBytes = imgSize) }
            }
        }

        fun onToggleBackgroundMonitoring(enabled: Boolean) {
            viewModelScope.launch {
                notificationConfigDataStore.setPushEnabled(enabled)
                if (enabled) {
                    PriceMonitorService.start(appContext)
                } else {
                    PriceMonitorService.stop(appContext)
                }
            }
        }

        fun refreshBatteryOptimizationStatus() {
            val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as PowerManager
            val isIgnoring = powerManager.isIgnoringBatteryOptimizations(appContext.packageName)
            _uiState.update { it.copy(isBatteryOptimizationDisabled = isIgnoring) }
        }

        fun onToggleKeyshop(enabled: Boolean) {
            viewModelScope.launch { userPreferences.saveKeyshopEnabled(enabled) }
        }

        fun onToggleHltb(enabled: Boolean) {
            viewModelScope.launch { userPreferences.saveHltbEnabled(enabled) }
        }

        fun onToggleProtonDb(enabled: Boolean) {
            viewModelScope.launch { userPreferences.saveProtonDbEnabled(enabled) }
        }

        fun onToggleDynamicColors(enabled: Boolean) {
            viewModelScope.launch { userPreferences.saveDynamicColorsEnabled(enabled) }
        }

        fun onToggleTwitchStreams(enabled: Boolean) {
            viewModelScope.launch { userPreferences.saveTwitchStreamsEnabled(enabled) }
        }

        fun onToggleSteamPlayers(enabled: Boolean) {
            viewModelScope.launch { userPreferences.saveSteamPlayersEnabled(enabled) }
        }

        fun onScheduleChanged(
            hour: Int,
            minute: Int,
            mode: NotificationMode,
            weekday: DayOfWeek,
        ) {
            viewModelScope.launch {
                notificationConfigDataStore.setSchedule(hour, minute, mode, weekday)
                priceAlertRepository.clearAlertLog()
                priceAlertScheduler.reschedule()
            }
        }
    }
