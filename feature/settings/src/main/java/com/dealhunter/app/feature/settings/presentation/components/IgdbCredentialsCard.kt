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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.dealhunter.app.core.ui.util.openWebUri

/**
 * Card específico pra credenciais IGDB/Twitch (Client ID + access token, ou Client ID + Client Secret).
 * Diferente do [ApiKeyCard] padrão (que assume uma única string), aqui são
 * dois campos que precisam ser salvos juntos. Validação testa via Twitch
 * Helix `/games?name=Hades` — qualquer resposta 200 prova que ambas as
 * credenciais funcionam.
 */
@Composable
fun IgdbCredentialsCard(
    title: String,
    description: String,
    currentClientId: String,
    currentToken: String,
    status: ApiKeyStatus,
    onSave: (clientId: String, token: String, clientSecret: String) -> Unit,
    onTest: (clientId: String, token: String, clientSecret: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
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
                IgdbCredentialsForm(
                    description = description,
                    currentClientId = currentClientId,
                    currentToken = currentToken,
                    status = status,
                    onSave = onSave,
                    onTest = onTest,
                )
            }
        }
    }
}

@Composable
private fun IgdbCredentialsForm(
    description: String,
    currentClientId: String,
    currentToken: String,
    status: ApiKeyStatus,
    onSave: (clientId: String, token: String, clientSecret: String) -> Unit,
    onTest: (clientId: String, token: String, clientSecret: String) -> Unit,
) {
    var clientIdInput by remember(currentClientId) { mutableStateOf(currentClientId) }
    var tokenInput by remember(currentToken) { mutableStateOf(currentToken) }
    var secretInput by remember { mutableStateOf("") }
    var showToken by remember { mutableStateOf(false) }
    var showSecret by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    // O token pode ficar em branco quando o Client Secret é informado: o app gera o token.
    val canSubmit = clientIdInput.isNotBlank() && (tokenInput.isNotBlank() || secretInput.isNotBlank())

    Column {
        Spacer(Modifier.height(8.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        TextButton(onClick = { uriHandler.openWebUri("https://dev.twitch.tv/console/apps") }) {
            Text("Como obter →")
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = clientIdInput,
            onValueChange = { clientIdInput = it },
            label = { Text("Client ID") },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Next,
                ),
            singleLine = true,
        )
        Spacer(Modifier.height(8.dp))
        SecretField(
            value = tokenInput,
            onValueChange = { tokenInput = it },
            label = if (secretInput.isNotBlank()) "Access Token (opcional)" else "Access Token",
            visible = showToken,
            onToggleVisible = { showToken = !showToken },
            imeAction = ImeAction.Next,
        )
        Spacer(Modifier.height(8.dp))
        SecretField(
            value = secretInput,
            onValueChange = { secretInput = it },
            label = "Client Secret (opcional)",
            visible = showSecret,
            onToggleVisible = { showSecret = !showSecret },
            imeAction = ImeAction.Done,
            supporting = "Permite ao app gerar e renovar o token sozinho.",
            onDone = { if (canSubmit) onSave(clientIdInput, tokenInput, secretInput) },
        )
        Spacer(Modifier.height(8.dp))
        Row {
            Button(
                onClick = { onSave(clientIdInput, tokenInput, secretInput) },
                enabled = canSubmit && status != ApiKeyStatus.VALIDATING,
            ) {
                Text("Salvar")
            }
            Spacer(Modifier.width(8.dp))
            TextButton(
                onClick = { onTest(clientIdInput, tokenInput, secretInput) },
                enabled = canSubmit && status != ApiKeyStatus.VALIDATING,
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

@Composable
private fun SecretField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    visible: Boolean,
    onToggleVisible: () -> Unit,
    imeAction: ImeAction,
    supporting: String? = null,
    onDone: () -> Unit = {},
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        supportingText = supporting?.let { { Text(it) } },
        modifier = Modifier.fillMaxWidth(),
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = onToggleVisible) {
                Icon(
                    if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = if (visible) "Ocultar" else "Mostrar",
                )
            }
        },
        keyboardOptions =
            KeyboardOptions(
                keyboardType = KeyboardType.Password,
                autoCorrectEnabled = false,
                imeAction = imeAction,
            ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        singleLine = true,
    )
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
