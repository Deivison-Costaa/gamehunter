package com.dealhunter.app.feature.settings.presentation

import android.content.Context
import android.net.Uri
import android.os.PowerManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dealhunter.app.core.data.database.DatabaseCleanup
import com.dealhunter.app.core.data.datastore.AlertRunStatus
import com.dealhunter.app.core.data.datastore.AlertRunStatusStore
import com.dealhunter.app.core.data.datastore.NotificationConfigDataStore
import com.dealhunter.app.core.data.datastore.NotificationMode
import com.dealhunter.app.core.data.datastore.UserPreferencesDataStore
import com.dealhunter.app.core.data.diagnostics.CrashReporter
import com.dealhunter.app.core.domain.repository.ApiKeyRepository
import com.dealhunter.app.core.domain.repository.InvalidBackupException
import com.dealhunter.app.core.domain.repository.MyListRepository
import com.dealhunter.app.core.domain.repository.PriceAlertRepository
import com.dealhunter.app.core.domain.repository.UserDataBackupRepository
import com.dealhunter.app.core.domain.usecase.CheckApiKeyUseCase
import com.dealhunter.app.core.domain.usecase.SaveApiKeyUseCase
import com.dealhunter.app.core.notifications.AlertRunHealth
import com.dealhunter.app.core.notifications.PriceAlertNotifier
import com.dealhunter.app.core.notifications.PriceAlertScheduler
import com.dealhunter.app.feature.settings.R
import com.dealhunter.app.feature.settings.presentation.components.ApiKeyStatus
import com.dealhunter.app.feature.settings.presentation.components.toStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.time.Clock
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
    val secureStorageAvailable: Boolean = true,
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
    val alertRunStatus: AlertRunStatus = AlertRunStatus(),
    val alertRunStale: Boolean = false,
    val isBatteryOptimizationDisabled: Boolean = false,
    val keyshopEnabled: Boolean = true,
    val allowMatureContent: Boolean = true,
    val hltbEnabled: Boolean = false,
    val protonDbEnabled: Boolean = true,
    val dynamicColorsEnabled: Boolean = false,
    val twitchStreamsEnabled: Boolean = true,
    val steamPlayersEnabled: Boolean = true,
    val disabledStores: Set<String> = emptySet(),
    val crashLog: String? = null,
    val backupBusy: Boolean = false,
    val backupMessage: String? = null,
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
        private val alertRunStatusStore: AlertRunStatusStore,
        private val userDataBackup: UserDataBackupRepository,
        private val clock: Clock,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(SettingsUiState())
        val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

        init {
            apiKeyRepository.getItadKey().launchAndCollect { key ->
                _uiState.update { state ->
                    state.copy(
                        currentItadKey = key ?: "",
                        itadKeyStatus =
                            if (key.isNullOrBlank()) ApiKeyStatus.UNCONFIGURED else ApiKeyStatus.VALID,
                    )
                }
            }
            apiKeyRepository.getGgDealsKey().launchAndCollect { key ->
                _uiState.update { state ->
                    state.copy(
                        currentGgDealsKey = key ?: "",
                        ggDealsKeyStatus =
                            if (key.isNullOrBlank()) ApiKeyStatus.UNCONFIGURED else ApiKeyStatus.VALID,
                    )
                }
            }

            combine(
                apiKeyRepository.getIgdbClientId(),
                apiKeyRepository.getIgdbToken(),
            ) { clientId, token -> clientId to token }
                .launchAndCollect { (clientId, token) ->
                    _uiState.update { state ->
                        state.copy(
                            currentIgdbClientId = clientId ?: "",
                            currentIgdbToken = token ?: "",
                            igdbStatus =
                                when {
                                    clientId.isNullOrBlank() || token.isNullOrBlank() -> ApiKeyStatus.UNCONFIGURED
                                    state.igdbStatus == ApiKeyStatus.INVALID -> ApiKeyStatus.INVALID
                                    else -> ApiKeyStatus.VALID
                                },
                        )
                    }
                }
            myListRepository.getSavedGames().launchAndCollect { games ->
                _uiState.update { it.copy(savedGamesCount = games.size) }
            }
            priceAlertRepository.getAllGameAlerts().launchAndCollect { alerts ->
                _uiState.update { it.copy(priceAlertsCount = alerts.size) }
            }
            refreshStorageStats()
            refreshBatteryOptimizationStatus()
            refreshCrashLog()
            notificationConfigDataStore.getSchedule().launchAndCollect { schedule ->
                _uiState.update {
                    it.copy(
                        notifHour = schedule.hour,
                        notifMinute = schedule.minute,
                        notifMode = schedule.mode,
                        notifWeekday = schedule.weekday,
                    )
                }
            }
            apiKeyRepository.isSecureStorageAvailable().launchAndCollect { available ->
                _uiState.update { it.copy(secureStorageAvailable = available) }
            }
            combine(alertRunStatusStore.getStatus(), notificationConfigDataStore.getSchedule()) { status, schedule ->
                status to AlertRunHealth.isStale(clock.millis(), schedule, status.lastSuccessfulRunAt)
            }.launchAndCollect { (status, stale) ->
                _uiState.update { it.copy(alertRunStatus = status, alertRunStale = stale) }
            }
            userPreferences.getAllowMatureContent().launchAndCollect { allowed ->
                _uiState.update { it.copy(allowMatureContent = allowed) }
            }
            userPreferences.getKeyshopEnabled().launchAndCollect { enabled ->
                _uiState.update { it.copy(keyshopEnabled = enabled) }
            }
            userPreferences.getHltbEnabled().launchAndCollect { enabled ->
                _uiState.update { it.copy(hltbEnabled = enabled) }
            }
            userPreferences.getProtonDbEnabled().launchAndCollect { enabled ->
                _uiState.update { it.copy(protonDbEnabled = enabled) }
            }
            userPreferences.getDynamicColorsEnabled().launchAndCollect { enabled ->
                _uiState.update { it.copy(dynamicColorsEnabled = enabled) }
            }
            userPreferences.getTwitchStreamsEnabled().launchAndCollect { enabled ->
                _uiState.update { it.copy(twitchStreamsEnabled = enabled) }
            }
            userPreferences.getSteamPlayersEnabled().launchAndCollect { enabled ->
                _uiState.update { it.copy(steamPlayersEnabled = enabled) }
            }
            userPreferences.getDisabledStores().launchAndCollect { stores ->
                _uiState.update { it.copy(disabledStores = stores) }
            }
        }

        // Helper: lança collect em viewModelScope com .catch para proteger contra IOException
        // de DataStore — evita que uma única falha de IO mate permanentemente o scope do ViewModel.
        private fun <T> Flow<T>.launchAndCollect(action: suspend (T) -> Unit) {
            viewModelScope.launch {
                this@launchAndCollect
                    .catch { Timber.e(it, "SettingsViewModel flow error") }
                    .collect(action)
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
                val result = checkApiKeyUseCase.validate(key)
                _uiState.update { it.copy(itadKeyStatus = result.toStatus()) }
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
                val result = apiKeyRepository.validateGgDealsKey(key)
                _uiState.update { it.copy(ggDealsKeyStatus = result.toStatus()) }
            }
        }

        fun onSaveIgdbCredentials(
            clientId: String,
            token: String,
            clientSecret: String,
        ) {
            viewModelScope.launch {
                _uiState.update { it.copy(igdbStatus = ApiKeyStatus.VALIDATING) }
                // Sem token mas com Client Secret: o app gera o token sozinho (e depois o renova).
                val finalToken = resolveIgdbToken(clientId, token, clientSecret)
                if (finalToken == null) {
                    _uiState.update { it.copy(igdbStatus = ApiKeyStatus.INVALID) }
                    return@launch
                }
                // Credencial com caractere fora do ASCII imprimível não pode ir num header HTTP:
                // o repositório recusa e o card mostra "inválida" em vez de gravar um valor que quebraria as chamadas.
                val gravou =
                    try {
                        saveApiKeyUseCase.saveIgdbCredentials(clientId, finalToken, clientSecret.takeIf { it.isNotBlank() })
                        true
                    } catch (e: IllegalArgumentException) {
                        Timber.w(e, "SettingsViewModel: credenciais IGDB recusadas")
                        false
                    }
                // Reseta status pra VALID — o flow de credenciais vai sincronizar.
                // Se as credenciais forem inválidas, o usuário descobre via Testar
                // ou via card "Ao vivo no Twitch" não aparecendo (graceful hide).
                _uiState.update { it.copy(igdbStatus = if (gravou) ApiKeyStatus.VALID else ApiKeyStatus.INVALID) }
            }
        }

        fun onTestIgdbCredentials(
            clientId: String,
            token: String,
            clientSecret: String,
        ) {
            viewModelScope.launch {
                _uiState.update { it.copy(igdbStatus = ApiKeyStatus.VALIDATING) }
                val finalToken = resolveIgdbToken(clientId, token, clientSecret)
                if (finalToken == null) {
                    _uiState.update { it.copy(igdbStatus = ApiKeyStatus.INVALID) }
                    return@launch
                }
                val result = apiKeyRepository.validateIgdbCredentials(clientId, finalToken)
                _uiState.update { it.copy(igdbStatus = result.toStatus()) }
            }
        }

        /** O token digitado, ou um novo gerado pela Twitch quando só o Client Secret foi informado; `null` se não der. */
        private suspend fun resolveIgdbToken(
            clientId: String,
            token: String,
            clientSecret: String,
        ): String? = when {
            token.isNotBlank() -> token
            clientSecret.isNotBlank() -> apiKeyRepository.generateIgdbToken(clientId, clientSecret)
            else -> null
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

        /** Grava o backup no arquivo escolhido pelo usuário (seletor de documentos do sistema). */
        fun onExportBackup(uri: Uri) {
            if (_uiState.value.backupBusy) return
            viewModelScope.launch {
                _uiState.update { it.copy(backupBusy = true) }
                val message =
                    try {
                        val text = userDataBackup.exportJson()
                        withContext(Dispatchers.IO) {
                            appContext.contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
                                ?: error("sem saída")
                        }
                        appContext.getString(R.string.backup_exported)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Timber.w(e, "SettingsViewModel: falha ao exportar o backup")
                        appContext.getString(R.string.backup_export_failed)
                    }
                _uiState.update { it.copy(backupBusy = false, backupMessage = message) }
            }
        }

        /** Lê o arquivo escolhido e adiciona o que faltar; um arquivo inválido não altera nada. */
        fun onImportBackup(uri: Uri) {
            if (_uiState.value.backupBusy) return
            viewModelScope.launch {
                _uiState.update { it.copy(backupBusy = true) }
                val message =
                    try {
                        val text = withContext(Dispatchers.IO) { readBackupText(uri) }
                        val r = userDataBackup.importJson(text)
                        appContext.getString(R.string.backup_imported, r.gamesAdded, r.gamesSkipped, r.alertsAdded)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: InvalidBackupException) {
                        e.message ?: appContext.getString(R.string.backup_import_failed)
                    } catch (e: Exception) {
                        Timber.w(e, "SettingsViewModel: falha ao importar o backup")
                        appContext.getString(R.string.backup_import_failed)
                    }
                _uiState.update { it.copy(backupBusy = false, backupMessage = message) }
            }
        }

        fun onBackupMessageShown() {
            _uiState.update { it.copy(backupMessage = null) }
        }

        private fun readBackupText(uri: Uri): String {
            val stream = appContext.contentResolver.openInputStream(uri) ?: error("sem entrada")
            stream.bufferedReader(Charsets.UTF_8).use { reader ->
                val out = StringBuilder()
                val buffer = CharArray(READ_CHUNK)
                while (true) {
                    val n = reader.read(buffer)
                    if (n < 0) break
                    out.append(buffer, 0, n)
                    if (out.length > MAX_BACKUP_CHARS) throw InvalidBackupException(appContext.getString(R.string.backup_import_too_big))
                }
                return out.toString()
            }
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

        fun refreshBatteryOptimizationStatus() {
            val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as PowerManager
            val isIgnoring = powerManager.isIgnoringBatteryOptimizations(appContext.packageName)
            _uiState.update { it.copy(isBatteryOptimizationDisabled = isIgnoring) }
        }

        fun refreshCrashLog() {
            viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                val log = CrashReporter.readDiagnostics(appContext)
                _uiState.update { it.copy(crashLog = log) }
            }
        }

        fun onClearCrashLog() {
            viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                CrashReporter.clearCrashLog(appContext)
                _uiState.update { it.copy(crashLog = null) }
            }
        }

        fun onToggleAllowMatureContent(enabled: Boolean) {
            viewModelScope.launch { userPreferences.saveAllowMatureContent(enabled) }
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

        fun onToggleStore(
            storeKey: String,
            disabled: Boolean,
        ) {
            viewModelScope.launch { userPreferences.setStoreDisabled(storeKey, disabled) }
        }

        fun onScheduleChanged(
            hour: Int,
            minute: Int,
            mode: NotificationMode,
            weekday: DayOfWeek,
        ) {
            viewModelScope.launch {
                notificationConfigDataStore.setSchedule(hour, minute, mode, weekday)
                priceAlertScheduler.reschedule()
            }
        }
    }

private const val MAX_BACKUP_CHARS = 5_000_000
private const val READ_CHUNK = 8_192
