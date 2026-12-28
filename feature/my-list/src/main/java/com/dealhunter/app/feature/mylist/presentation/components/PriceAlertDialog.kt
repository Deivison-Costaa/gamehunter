package com.dealhunter.app.feature.mylist.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.dealhunter.app.core.domain.model.AlertType
import com.dealhunter.app.core.domain.model.KEYSHOP_STORE_ID
import com.dealhunter.app.core.domain.model.PriceAlert
import com.dealhunter.app.core.domain.model.Store
import com.dealhunter.app.core.domain.util.parseBrlAmount
import java.time.Instant
import java.util.Locale

private val CyanAccent = Color(0xFF00E5C8)

// Desconto mínimo do alerta: 0% avisaria de qualquer preço, então o slider começa em 5%.
private const val MIN_DISCOUNT = 5f
private const val DEFAULT_DISCOUNT = 50f

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PriceAlertDialog(
    gameId: String?, // null = alerta global
    gameTitle: String?,
    currentAlert: PriceAlert?,
    stores: List<Store>,
    onSave: (PriceAlert) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    // rememberSaveable: os campos do formulário sobrevivem à rotação de tela.
    // A key inclui gameId para resetar corretamente ao abrir outro jogo sem fechar o dialog.
    var isEnabled by rememberSaveable(gameId) { mutableStateOf(currentAlert?.isEnabled ?: true) }
    var alertType by rememberSaveable(gameId) { mutableStateOf(currentAlert?.alertType?.name ?: AlertType.PERCENTAGE.name) }
    val alertTypeEnum = remember(alertType) { AlertType.valueOf(alertType) }
    val initialDiscount =
        currentAlert
            ?.threshold
            ?.takeIf { currentAlert.alertType == AlertType.PERCENTAGE }
            ?.toFloat()
            ?.coerceIn(MIN_DISCOUNT, 100f) ?: DEFAULT_DISCOUNT
    var discountSlider by rememberSaveable(gameId) { mutableFloatStateOf(initialDiscount) }
    var priceText by rememberSaveable(gameId) {
        mutableStateOf(
            currentAlert
                ?.threshold
                ?.takeIf { currentAlert.alertType == AlertType.MAX_PRICE }
                ?.let { if (it == it.toLong().toDouble()) it.toLong().toString() else "%.2f".format(Locale.US, it).replace('.', ',') }
                ?: "",
        )
    }
    // selectedStoreIds: List<Int> é serializável no Compose Saveable (primitivos).
    // Convertemos para Set apenas nas comparações/operações internas.
    var selectedStoreIdsList by rememberSaveable(gameId) {
        mutableStateOf(currentAlert?.storeIds ?: emptyList<Int>())
    }
    val selectedStoreIds = remember(selectedStoreIdsList) { selectedStoreIdsList.toSet() }

    val title =
        if (gameId == null) {
            "Alerta Global"
        } else if (gameTitle != null) {
            "Alerta: $gameTitle"
        } else {
            "Configurar Alerta"
        }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0D1220),
        title = {
            Text(title, color = MaterialTheme.colorScheme.onSurface)
        },
        text = {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Toggle habilitado
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Alerta ativo", color = MaterialTheme.colorScheme.onSurface)
                    Switch(
                        checked = isEnabled,
                        onCheckedChange = { isEnabled = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = CyanAccent, checkedTrackColor = CyanAccent.copy(alpha = 0.4f)),
                    )
                }

                // Tipo de alerta
                Text(
                    "Tipo de alerta",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    RadioButton(
                        selected = alertTypeEnum == AlertType.PERCENTAGE,
                        onClick = { alertType = AlertType.PERCENTAGE.name },
                        colors = RadioButtonDefaults.colors(selectedColor = CyanAccent),
                    )
                    Text("Desconto mínimo (%)", color = MaterialTheme.colorScheme.onSurface)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    RadioButton(
                        selected = alertTypeEnum == AlertType.MAX_PRICE,
                        onClick = { alertType = AlertType.MAX_PRICE.name },
                        colors = RadioButtonDefaults.colors(selectedColor = CyanAccent),
                    )
                    Text("Preço máximo (R$)", color = MaterialTheme.colorScheme.onSurface)
                }

                // Valor
                if (alertTypeEnum == AlertType.PERCENTAGE) {
                    Text(
                        "Desconto mínimo: ${discountSlider.toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanAccent,
                    )
                    Slider(
                        value = discountSlider,
                        onValueChange = { discountSlider = (it / 5f).toInt() * 5f },
                        valueRange = MIN_DISCOUNT..100f,
                        steps = 18,
                        colors =
                            SliderDefaults.colors(
                                thumbColor = CyanAccent,
                                activeTrackColor = CyanAccent,
                            ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                        label = { Text("Preço máximo (R$)") },
                        isError = priceText.isNotBlank() && parseBrlAmount(priceText) == null,
                        supportingText = {
                            if (priceText.isNotBlank() && parseBrlAmount(priceText) == null) {
                                Text("Informe um valor maior que zero, por exemplo 49,90")
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // Seleção de lojas
                Text(
                    "Lojas (vazio = todas)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    // Keyshop sempre disponível (GG.deals)
                    val keyshopSelected = KEYSHOP_STORE_ID in selectedStoreIds
                    FilterChip(
                        selected = keyshopSelected,
                        onClick = {
                            selectedStoreIdsList =
                                if (keyshopSelected) {
                                    selectedStoreIdsList - KEYSHOP_STORE_ID
                                } else {
                                    selectedStoreIdsList + KEYSHOP_STORE_ID
                                }
                        },
                        label = { Text("Keyshop", style = MaterialTheme.typography.labelSmall) },
                        colors =
                            FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanAccent.copy(alpha = 0.2f),
                                selectedLabelColor = CyanAccent,
                            ),
                    )
                    stores.forEach { store ->
                        val storeIntId = store.id.toIntOrNull() ?: return@forEach
                        val selected = storeIntId in selectedStoreIds
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedStoreIdsList =
                                    if (selected) {
                                        selectedStoreIdsList - storeIntId
                                    } else {
                                        selectedStoreIdsList + storeIntId
                                    }
                            },
                            label = { Text(store.name, style = MaterialTheme.typography.labelSmall) },
                            colors =
                                FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanAccent.copy(alpha = 0.2f),
                                    selectedLabelColor = CyanAccent,
                                ),
                        )
                    }
                }

                if (currentAlert != null) {
                    Spacer(Modifier.height(4.dp))
                    TextButton(
                        onClick = onDelete,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Remover alerta", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val threshold =
                        if (alertTypeEnum == AlertType.PERCENTAGE) {
                            discountSlider.toDouble()
                        } else {
                            parseBrlAmount(priceText) ?: return@TextButton
                        }
                    val effectiveGameId = gameId ?: ""
                    onSave(
                        PriceAlert(
                            gameId = effectiveGameId,
                            alertType = alertTypeEnum,
                            threshold = threshold,
                            storeIds = selectedStoreIds.toList(),
                            isEnabled = isEnabled,
                            createdAt = currentAlert?.createdAt ?: Instant.now(),
                        ),
                    )
                },
            ) {
                Text("Salvar", color = CyanAccent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
    )
}
