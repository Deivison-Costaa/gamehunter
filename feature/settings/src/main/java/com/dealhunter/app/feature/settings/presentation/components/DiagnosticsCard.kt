package com.dealhunter.app.feature.settings.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiagnosticsCard(
    hasCrashLog: Boolean,
    crashLogPreview: String?,
    onShare: () -> Unit,
    onCopy: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showLogDialog by remember { mutableStateOf(false) }

    if (showLogDialog && !crashLogPreview.isNullOrBlank()) {
        AlertDialog(
            onDismissRequest = { showLogDialog = false },
            confirmButton = {
                TextButton(onClick = { showLogDialog = false }) { Text("Fechar") }
            },
            dismissButton = {
                TextButton(onClick = onCopy) { Text("Copiar tudo") }
            },
            title = { Text("Diagnóstico") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = crashLogPreview,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            },
        )
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.BugReport,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "  Diagnóstico",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text =
                    if (hasCrashLog) {
                        "Há informações de diagnóstico (crashes e avisos recentes, sem suas chaves de API). " +
                            "Compartilhe com o desenvolvedor para ajudar a corrigir o problema."
                    } else {
                        "Nada registrado. Se o app fechar inesperadamente ou algo falhar, o diagnóstico aparece aqui."
                    },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (hasCrashLog) {
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { showLogDialog = true }) { Text("Ver") }
                    TextButton(onClick = onCopy) { Text("Copiar") }
                    TextButton(onClick = onShare) { Text("Compartilhar") }
                    TextButton(onClick = onClear) {
                        Text("Limpar", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}
