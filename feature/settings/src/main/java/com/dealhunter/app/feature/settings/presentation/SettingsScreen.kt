package com.dealhunter.app.feature.settings.presentation

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dealhunter.app.feature.settings.presentation.components.ApiKeyCard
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { paddingValues ->
        Column(
            modifier = modifier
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

            ApiKeyCard(
                title = "IsThereAnyDeal (ITAD)",
                description = "Necessária para preços, deals e alertas de wishlist. " +
                    "Obtenha gratuitamente em isthereanydeal.com/dev.",
                currentKey = uiState.currentItadKey,
                status = uiState.itadKeyStatus,
                onSave = viewModel::onSaveItadKey,
                onTest = viewModel::onTestItadKey,
            )

            Spacer(Modifier.height(8.dp))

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

            // ── About section ──────────────────────────────────────────────────
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Sobre",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(vertical = 4.dp),
            )
            Text(
                text = "GameHunter v1.3.0 — Rastreador de preços de jogos",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
