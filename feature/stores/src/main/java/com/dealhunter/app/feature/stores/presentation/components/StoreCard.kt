package com.dealhunter.app.feature.stores.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dealhunter.app.core.domain.model.Store
import com.dealhunter.app.core.ui.theme.DealHunterTheme

@Composable
fun StoreCard(
    store: Store,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val badgeColor = Color(store.color)
    val initialColor =
        if (badgeColor.luminance() > 0.5f) Color.Black else Color.White

    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
            ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(badgeColor),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = store.name.firstOrNull()?.uppercase() ?: "?",
                    style = MaterialTheme.typography.titleLarge,
                    color = initialColor,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = store.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text =
                        if (store.dealsCount > 0) {
                            "${store.dealsCount} ofertas ativas"
                        } else {
                            "Sem ofertas no momento"
                        },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF080B14)
@Composable
private fun StoreCardPreview() {
    DealHunterTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StoreCard(
                store =
                    Store(
                        id = "61",
                        name = "Steam",
                        logoUrl = "",
                        color = 0xFF1B2838,
                        dealsCount = 2543,
                    ),
                onClick = {},
            )
            StoreCard(
                store =
                    Store(
                        id = "35",
                        name = "GOG",
                        logoUrl = "",
                        color = 0xFF86328A,
                        dealsCount = 412,
                    ),
                onClick = {},
            )
        }
    }
}
