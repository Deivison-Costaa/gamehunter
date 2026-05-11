package com.dealhunter.app.feature.home.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dealhunter.app.core.domain.model.Deal
import com.dealhunter.app.core.domain.model.Game
import com.dealhunter.app.core.ui.components.GameCard

@Composable
fun F2PSection(
    games: List<Game>,
    onGameClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (games.isEmpty()) return

    Column(modifier = modifier) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "🕹️ Free-to-Play",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        Spacer(Modifier.height(8.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(games, key = { it.id }) { game ->
                val fakeDeal =
                    Deal(
                        id = game.id,
                        gameId = game.id,
                        title = game.title,
                        coverUrl = game.coverUrl,
                        salePrice = 0.0,
                        normalPrice = 0.0,
                        savings = 0,
                        storeName = "F2P",
                        storeId = "f2p",
                        dealUrl = "",
                        isFree = true,
                    )
                GameCard(
                    deal = fakeDeal,
                    onClick = { onGameClick(game.id) },
                    modifier = Modifier.width(160.dp),
                )
            }
        }
    }
}
