package com.dealhunter.app.feature.deals.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import com.dealhunter.app.core.domain.repository.DealsFilter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterBottomSheet(
    currentFilter: DealsFilter,
    availableStores: List<Store>,
    onApply: (DealsFilter) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var minDiscount by remember { mutableFloatStateOf(currentFilter.minDiscount.toFloat()) }
    var maxPrice by remember { mutableStateOf(currentFilter.maxPrice?.toFloat() ?: 100f) }
    val selectedStores = remember { mutableStateListOf<String>().also { it.addAll(currentFilter.storeIds) } }
    var sortBy by remember { mutableStateOf(currentFilter.sortBy) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Filtros", style = MaterialTheme.typography.titleLarge)

            // Discount
            Text(
                "Desconto mínimo: ${minDiscount.toInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Slider(
                value = minDiscount,
                onValueChange = { minDiscount = it },
                valueRange = 0f..95f,
                steps = 18,
                modifier = Modifier.fillMaxWidth(),
            )

            // Sort
            Text("Ordenar por", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("trending" to "Trending", "price:asc" to "Menor preço", "cut:desc" to "Maior desconto")
                    .forEach { (value, label) ->
                        FilterChip(
                            selected = sortBy == value,
                            onClick = { sortBy = value },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
            }

            // Stores
            if (availableStores.isNotEmpty()) {
                Text("Lojas", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    availableStores.take(5).forEach { store ->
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(onClick = {
                    minDiscount = 0f
                    maxPrice = 100f
                    selectedStores.clear()
                    sortBy = "trending"
                }) {
                    Text("Limpar")
                }
                Button(onClick = {
                    onApply(
                        DealsFilter(
                            minDiscount = minDiscount.toInt(),
                            maxPrice = if (maxPrice >= 100f) null else maxPrice.toDouble(),
                            storeIds = selectedStores.toList(),
                            sortBy = sortBy,
                        )
                    )
                }) {
                    Text("Aplicar")
                }
            }
        }
    }
}
