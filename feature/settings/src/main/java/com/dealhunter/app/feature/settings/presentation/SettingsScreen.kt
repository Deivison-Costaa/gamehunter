package com.dealhunter.app.feature.settings.presentation

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dealhunter.app.core.data.diagnostics.CrashReporter
import com.dealhunter.app.core.data.util.ExcludedStoreKeys
import com.dealhunter.app.core.domain.util.suspendRunCatching
import com.dealhunter.app.feature.settings.presentation.components.AlertRunStatusCard
import com.dealhunter.app.feature.settings.presentation.components.ApiKeyCard
import com.dealhunter.app.feature.settings.presentation.components.BackupCard
import com.dealhunter.app.feature.settings.presentation.components.DiagnosticsCard
import com.dealhunter.app.feature.settings.presentation.components.IgdbCredentialsCard
import com.dealhunter.app.feature.settings.presentation.components.NotificationScheduleCard
import com.dealhunter.app.feature.settings.presentation.components.OfflineStorageCard
import com.dealhunter.app.feature.settings.presentation.components.RestartDialog
import com.jakewharton.processphoenix.ProcessPhoenix

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    // Esta tela exibe chaves de API: bloqueia captura de tela, gravação e miniatura em "recentes".
    DisposableEffect(context) {
        val window = context.findHostActivity()?.window
        window?.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
    }

    // Atualiza status de bateria ao voltar do Settings do Android
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer =
            androidx.lifecycle.LifecycleEventObserver { _, event ->
                if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                    viewModel.refreshBatteryOptimizationStatus()
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.notificationTestTriggered) {
        if (uiState.notificationTestTriggered) {
            snackbarHostState.showSnackbar("Verificação de alertas iniciada. Notificação chegará em instantes se houver deals.")
            viewModel.onDismissNotificationTestFeedback()
        }
    }

    LaunchedEffect(uiState.cacheClearedFeedback) {
        if (uiState.cacheClearedFeedback) {
            snackbarHostState.showSnackbar("Cache limpo. Seus jogos salvos e alertas foram preservados.")
            viewModel.onDismissCacheClearedFeedback()
        }
    }

    LaunchedEffect(uiState.backupMessage) {
        uiState.backupMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onBackupMessageShown()
        }
    }

    if (uiState.showRestartDialog) {
        RestartDialog(
            onConfirm = {
                viewModel.onConfirmRestart {
                    ProcessPhoenix.triggerRebirth(context)
                }
            },
            onDismiss = viewModel::onDismissRestartDialog,
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Configurações") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                    ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { paddingValues ->
        Column(
            modifier =
                modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // ── API Keys section ───────────────────────────────────────────────
            Text(
                text = "Chaves de API",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(vertical = 4.dp),
            )
            if (!uiState.secureStorageAvailable) {
                Text(
                    text =
                        "Não foi possível abrir o armazenamento seguro deste aparelho. As chaves " +
                            "digitadas valem só até fechar o app e precisarão ser digitadas de novo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            ApiKeyCard(
                title = "IsThereAnyDeal (ITAD)",
                description =
                    "Necessária para preços, deals e alertas de wishlist. " +
                        "Obtenha gratuitamente em isthereanydeal.com/dev.",
                currentKey = uiState.currentItadKey,
                status = uiState.itadKeyStatus,
                onSave = viewModel::onSaveItadKey,
                onTest = { key -> viewModel.onTestItadKey(key) },
            )

            Spacer(Modifier.height(8.dp))

            ApiKeyCard(
                title = "GG.Deals",
                description =
                    "Opcional. Exibe o melhor preço em Keyshops na tela de detalhes do jogo. " +
                        "Obtenha gratuitamente em gg.deals/settings.",
                currentKey = uiState.currentGgDealsKey,
                status = uiState.ggDealsKeyStatus,
                onSave = viewModel::onSaveGgDealsKey,
                onTest = { key -> viewModel.onTestGgDealsKey(key) },
            )

            Spacer(Modifier.height(8.dp))

            IgdbCredentialsCard(
                title = "IGDB / Twitch",
                description =
                    "Opcional. Habilita o card 'Ao vivo no Twitch' na tela de detalhe. " +
                        "Credencial Twitch gratuita, criada em dev.twitch.tv/console/apps. " +
                        "Informe o Client ID e o Client Secret e o app gera e renova o token sozinho " +
                        "(ele expira em ~60 dias). Sem o Secret, cole o token e renove-o à mão.",
                currentClientId = uiState.currentIgdbClientId,
                currentToken = uiState.currentIgdbToken,
                status = uiState.igdbStatus,
                onSave = viewModel::onSaveIgdbCredentials,
                onTest = viewModel::onTestIgdbCredentials,
            )

            Spacer(Modifier.height(8.dp))

            // ── Preços section ─────────────────────────────────────────────────
            Text(
                text = "Preços",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(vertical = 4.dp),
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors =
                    CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    ),
            ) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Preços de Keyshop",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Exibe e usa preços de keyshops (GG.Deals) nos cards e listas",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = uiState.keyshopEnabled,
                        onCheckedChange = viewModel::onToggleKeyshop,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors =
                    CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    ),
            ) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Permitir conteúdo adulto",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text =
                                "Ligado, o app informa à Steam que você é maior de idade para carregar trailers e " +
                                    "detalhes de jogos com restrição de idade. Desligado, esses jogos podem aparecer sem mídia.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = uiState.allowMatureContent,
                        onCheckedChange = viewModel::onToggleAllowMatureContent,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors =
                    CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    ),
            ) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tempo de jogo para finalizar",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text =
                                "Mostra tempo médio em horas para finalizar o jogo na tela de detalhe. " +
                                    "(Main / Main+Sides / 100%) (HowLongToBeat)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = uiState.hltbEnabled,
                        onCheckedChange = viewModel::onToggleHltb,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors =
                    CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    ),
            ) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Compatibilidade Steam Deck (ProtonDB)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text =
                                "Mostra o tier ProtonDB (Platinum / Gold / Silver / Bronze / Borked) " +
                                    "na tela de detalhe pra jogos do Steam.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = uiState.protonDbEnabled,
                        onCheckedChange = viewModel::onToggleProtonDb,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors =
                    CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    ),
            ) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Streams ao vivo (Twitch)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text =
                                "Mostra contagem de canais ao vivo e viewers no detalhe do jogo. " +
                                    "Reusa as credenciais Twitch/IGDB já configuradas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = uiState.twitchStreamsEnabled,
                        onCheckedChange = viewModel::onToggleTwitchStreams,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors =
                    CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    ),
            ) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Jogadores online (Steam)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text =
                                "Mostra a contagem ao vivo de jogadores e os picos recentes " +
                                    "na tela de detalhe pra jogos do Steam.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = uiState.steamPlayersEnabled,
                        onCheckedChange = viewModel::onToggleSteamPlayers,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // ── Lojas e Plataformas section ────────────────────────────────────
            Text(
                text = "Lojas e Plataformas",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(vertical = 4.dp),
            )

            // Card expansível — permite ativar/desativar cada plataforma individualmente.
            var platformExpanded by rememberSaveable { mutableStateOf(false) }
            val excludedStores = remember { ExcludedStoreKeys.ALL }
            val disabledCount = uiState.disabledStores.size

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors =
                    CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    ),
            ) {
                Column {
                    // Header — sempre visível, toque expande/recolhe
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable { platformExpanded = !platformExpanded }
                                .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Lojas Ativas",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = if (disabledCount == 0) {
                                    "Todas as plataformas ativas"
                                } else {
                                    "$disabledCount ${if (disabledCount == 1) "plataforma desativada" else "plataformas desativadas"}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = if (platformExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (platformExpanded) "Recolher" else "Expandir",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    // Conteúdo expansível — um toggle por loja
                    AnimatedVisibility(visible = platformExpanded) {
                        Column {
                            HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.15f))
                            excludedStores.forEach { (key, name) ->
                                Row(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Switch(
                                        checked = key !in uiState.disabledStores,
                                        onCheckedChange = { enabled ->
                                            // enabled=true → loja visível → não está no set de desativadas
                                            viewModel.onToggleStore(key, disabled = !enabled)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // ── Aparência section ──────────────────────────────────────────────
            // Material You / cores dinâmicas só existem a partir do Android 12 (API 31);
            // em versões anteriores a seção fica oculta pra evitar confusão.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Text(
                    text = "Aparência",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(vertical = 4.dp),
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors =
                        CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        ),
                ) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Cores dinâmicas (Material You)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text =
                                    "Adapta a paleta do app ao wallpaper do sistema. " +
                                        "Tier badges (ProtonDB, Steam, etc) seguem fixos.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = uiState.dynamicColorsEnabled,
                            onCheckedChange = viewModel::onToggleDynamicColors,
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
            }

            // ── Storage section ────────────────────────────────────────────────
            Text(
                text = "Armazenamento",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(vertical = 4.dp),
            )

            OfflineStorageCard(
                savedGamesCount = uiState.savedGamesCount,
                priceAlertsCount = uiState.priceAlertsCount,
                databaseSizeBytes = uiState.databaseSizeBytes,
                imageCacheSizeBytes = uiState.imageCacheSizeBytes,
                isClearingCache = uiState.isClearingCache,
                onClearCache = viewModel::onClearCache,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(8.dp))

            DiagnosticsCard(
                hasCrashLog = !uiState.crashLog.isNullOrBlank(),
                crashLogPreview = uiState.crashLog,
                onShare = {
                    val file = CrashReporter.writeDiagnosticsFile(context) ?: return@DiagnosticsCard
                    val uri =
                        FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            file,
                        )
                    val intent =
                        Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "GameHunter diagnóstico")
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                    context.startActivity(
                        Intent.createChooser(intent, "Compartilhar log de crash"),
                    )
                },
                onCopy = {
                    val log = uiState.crashLog
                    if (!log.isNullOrBlank()) {
                        val clipboard =
                            context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(
                            ClipData.newPlainText("GameHunter crash log", log),
                        )
                        // Android 13+ exibe sua própria confirmação de cópia; evita Toast duplicado.
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                            Toast.makeText(context, "Log copiado", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onClear = viewModel::onClearCrashLog,
                modifier = Modifier.fillMaxWidth(),
            )

            // ── Notificações section ───────────────────────────────────────────
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Notificações",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(vertical = 4.dp),
            )
            NotificationScheduleCard(
                hour = uiState.notifHour,
                minute = uiState.notifMinute,
                mode = uiState.notifMode,
                weekday = uiState.notifWeekday,
                onScheduleChanged = viewModel::onScheduleChanged,
                modifier = Modifier.fillMaxWidth(),
            )
            AlertRunStatusCard(
                status = uiState.alertRunStatus,
                stale = uiState.alertRunStale,
                modifier = Modifier.fillMaxWidth(),
            )
            // Card de otimização de bateria
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors =
                    CardDefaults.cardColors(
                        containerColor =
                            if (uiState.isBatteryOptimizationDisabled) {
                                Color(0xFF1B3A2D)
                            } else {
                                MaterialTheme.colorScheme.errorContainer
                            },
                    ),
            ) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector =
                            if (uiState.isBatteryOptimizationDisabled) {
                                Icons.Default.CheckCircle
                            } else {
                                Icons.Default.BatteryAlert
                            },
                        contentDescription = null,
                        tint =
                            if (uiState.isBatteryOptimizationDisabled) {
                                Color(0xFF4CAF50)
                            } else {
                                MaterialTheme.colorScheme.onErrorContainer
                            },
                        modifier = Modifier.size(24.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text =
                                if (uiState.isBatteryOptimizationDisabled) {
                                    "Otimização de bateria desativada"
                                } else {
                                    "Otimização de bateria ativa"
                                },
                            style = MaterialTheme.typography.bodyMedium,
                            color =
                                if (uiState.isBatteryOptimizationDisabled) {
                                    Color(0xFF4CAF50)
                                } else {
                                    MaterialTheme.colorScheme.onErrorContainer
                                },
                        )
                        if (!uiState.isBatteryOptimizationDisabled) {
                            Text(
                                text = "Notificações podem não chegar com o app fechado",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.7f),
                            )
                        }
                    }
                }
                if (!uiState.isBatteryOptimizationDisabled) {
                    Button(
                        onClick = {
                            suspendRunCatching {
                                val intent =
                                    Intent(
                                        android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                        Uri.parse("package:${context.packageName}"),
                                    )
                                context.startActivity(intent)
                            }
                        },
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    ) {
                        Text("Desativar otimização de bateria")
                    }
                }
            }

            Button(
                onClick = viewModel::onTestPriceAlerts,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Default.Notifications,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 8.dp),
                )
                Text("Testar alertas de preço agora")
            }

            BackupCard(
                busy = uiState.backupBusy,
                onExport = viewModel::onExportBackup,
                onImport = viewModel::onImportBackup,
            )

            // ── About section ──────────────────────────────────────────────────
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Sobre",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(vertical = 4.dp),
            )
            Text(
                text = "GameHunter v${rememberAppVersionName()} — Rastreador de preços de jogos",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Powered by IsThereAnyDeal, Steam & GG.Deals",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

/** Versão do app lida do pacote instalado: não precisa ser atualizada à mão a cada release. */
@Composable
private fun rememberAppVersionName(): String {
    val context = LocalContext.current
    return remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: "?"
    }
}
