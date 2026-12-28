package com.dealhunter.app.feature.settings.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.dealhunter.app.core.domain.model.KeyCheck

/** `UNVERIFIED`: o teste não pôde ser concluído (sem rede, tempo esgotado), o que não prova chave ruim. */
enum class ApiKeyStatus { UNCONFIGURED, VALID, INVALID, UNVERIFIED, VALIDATING }

fun KeyCheck.toStatus(): ApiKeyStatus = when (this) {
    KeyCheck.VALID -> ApiKeyStatus.VALID
    KeyCheck.INVALID -> ApiKeyStatus.INVALID
    KeyCheck.UNAVAILABLE -> ApiKeyStatus.UNVERIFIED
}

@Composable
fun ApiKeyCard(
    title: String,
    description: String,
    currentKey: String,
    status: ApiKeyStatus,
    onSave: (String) -> Unit,
    onTest: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(status == ApiKeyStatus.UNCONFIGURED) }
    var keyInput by remember(currentKey) { mutableStateOf(currentKey) }
    var showKey by remember { mutableStateOf(false) }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    Icons.Default.Key,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                StatusIndicator(status)
                Spacer(Modifier.width(8.dp))
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Recolher" else "Expandir",
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = keyInput,
                        onValueChange = { keyInput = it },
                        label = { Text("API Key") },
                        modifier = Modifier.fillMaxWidth(),
                        visualTransformation =
                            if (showKey) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                        trailingIcon = {
                            IconButton(onClick = { showKey = !showKey }) {
                                Icon(
                                    if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (showKey) "Ocultar" else "Mostrar",
                                )
                            }
                        },
                        keyboardOptions =
                            KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                autoCorrectEnabled = false,
                                imeAction = ImeAction.Done,
                            ),
                        keyboardActions = KeyboardActions(onDone = { onSave(keyInput) }),
                        singleLine = true,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row {
                        Button(
                            onClick = { onSave(keyInput) },
                            enabled = keyInput.isNotBlank() && status != ApiKeyStatus.VALIDATING,
                        ) {
                            Text("Salvar")
                        }
                        Spacer(Modifier.width(8.dp))
                        TextButton(
                            onClick = { onTest(keyInput) },
                            enabled = keyInput.isNotBlank() && status != ApiKeyStatus.VALIDATING,
                        ) {
                            if (status == ApiKeyStatus.VALIDATING) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp))
                            } else {
                                Text("Testar")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusIndicator(status: ApiKeyStatus) {
    when (status) {
        ApiKeyStatus.VALID ->
            Icon(
                Icons.Default.CheckCircle,
                contentDescription = "Válida",
                tint = Color(0xFF00E5C8),
                modifier = Modifier.size(20.dp),
            )
        ApiKeyStatus.INVALID ->
            Icon(
                Icons.Default.Error,
                contentDescription = "Inválida",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp),
            )
        ApiKeyStatus.UNVERIFIED ->
            Icon(
                Icons.Default.Warning,
                contentDescription = "Não foi possível validar (sem conexão ou serviço indisponível)",
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(20.dp),
            )
        ApiKeyStatus.VALIDATING -> CircularProgressIndicator(modifier = Modifier.size(20.dp))
        ApiKeyStatus.UNCONFIGURED ->
            Icon(
                Icons.Default.Error,
                contentDescription = "Não configurada",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
    }
}
