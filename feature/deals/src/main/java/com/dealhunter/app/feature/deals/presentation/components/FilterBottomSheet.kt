package com.dealhunter.app.feature.deals.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dealhunter.app.core.domain.model.Store
import com.dealhunter.app.core.domain.repository.DealFlagFilter
import com.dealhunter.app.core.domain.repository.DealsFilter
import com.dealhunter.app.core.ui.util.PriceFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterBottomSheet(
    currentFilter: DealsFilter,
    availableStores: List<Store>,
    onApply: (DealsFilter) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var minDiscount by remember { mutableFloatStateOf(currentFilter.minDiscount.toFloat()) }
    var priceRange by remember {
        mutableStateOf(
            (currentFilter.minPrice?.toFloat() ?: 0f)..(currentFilter.maxPrice?.toFloat() ?: 500f)
        )
    }
    var priceFilterEnabled by remember {
        mutableStateOf(currentFilter.minPrice != null || currentFilter.maxPrice != null)
    }
    val selectedStores = remember { mutableStateListOf<String>().also { it.addAll(currentFilter.storeIds) } }
    var sortBy by remember { mutableStateOf(currentFilter.sortBy) }
    var flagFilter by remember { mutableStateOf(currentFilter.flagFilter) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Filtros", style = MaterialTheme.typography.titleLarge)

            // ── Ordenação ──────────────────────────────────────
            Text("Ordenar por", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    "trending" to "Em Alta",
                    "price" to "Menor Preço",
                    "-price" to "Maior Preço",
                    "-cut" to "Maior Desconto",
                    "cut" to "Menor Desconto",
                    "title" to "A-Z",
                ).forEach { (value, label) ->
                    FilterChip(
                        selected = sortBy == value,
                        onClick = { sortBy = value },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // ── Filtro por Tipo ────────────────────────────────
            Text("Filtrar por", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    DealFlagFilter.NONE to "Todas",
                    DealFlagFilter.HISTORICAL_LOW to "Menor Preço Histórico",
                    DealFlagFilter.NEW_HISTORICAL_LOW to "Novo Menor Preço Histórico",
                    DealFlagFilter.LOWEST_STORE_PRICE to "Menor Preço da Loja",
                ).forEach { (value, label) ->
                    FilterChip(
                        selected = flagFilter == value,
                        onClick = { flagFilter = value },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // ── Desconto Mínimo ────────────────────────────────
            Text(
                "Desconto mínimo: ${minDiscount.toInt()}%",
                style = MaterialTheme.typography.titleSmall,
            )
            Slider(
                value = minDiscount,
                onValueChange = { minDiscount = (it / 5f).toInt() * 5f },
                valueRange = 0f..100f,
                steps = 19,
                modifier = Modifier.fillMaxWidth(),
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // ── Intervalo de Preço ─────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Intervalo de Preço", style = MaterialTheme.typography.titleSmall)
                FilterChip(
                    selected = priceFilterEnabled,
                    onClick = { priceFilterEnabled = !priceFilterEnabled },
                    label = {
                        Text(
                            if (priceFilterEnabled) "Ativo" else "Desativado",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    },
                )
            }
            if (priceFilterEnabled) {
                Text(
                    "${PriceFormatter.format(priceRange.start.toDouble())} — ${PriceFormatter.format(priceRange.endInclusive.toDouble())}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                RangeSlider(
                    value = priceRange,
                    onValueChange = { priceRange = it },
                    valueRange = 0f..500f,
                    steps = 49,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // ── Lojas ──────────────────────────────────────────
            if (availableStores.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Lojas", style = MaterialTheme.typography.titleSmall)
                    if (selectedStores.isNotEmpty()) {
                        TextButton(onClick = { selectedStores.clear() }) {
                            Text(
                                "Limpar (${selectedStores.size})",
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    availableStores.forEach { store ->
                        FilterChip(
                            selected = store.id in selectedStores,
                            onClick = {
                                if (store.id in selectedStores) selectedStores.remove(store.id)
                                else selectedStores.add(store.id)
                            },
                            label = { Text(store.name, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // ── Ações ──────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(onClick = {
                    minDiscount = 0f
                    priceRange = 0f..500f
                    priceFilterEnabled = false
                    selectedStores.clear()
                    sortBy = "trending"
                    flagFilter = DealFlagFilter.NONE
                }) {
                    Text("Limpar tudo")
                }
                Button(onClick = {
                    onApply(
                        DealsFilter(
                            minDiscount = minDiscount.toInt(),
                            minPrice = if (priceFilterEnabled && priceRange.start > 0f) priceRange.start.toDouble() else null,
                            maxPrice = if (priceFilterEnabled && priceRange.endInclusive < 500f) priceRange.endInclusive.toDouble() else null,
                            storeIds = selectedStores.toList(),
                            sortBy = sortBy,
                            flagFilter = flagFilter,
                        )
                    )
                }) {
                    Text("Aplicar")
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}
