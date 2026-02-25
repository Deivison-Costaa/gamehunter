package com.dealhunter.app.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.dealhunter.app.core.domain.model.Deal
import com.dealhunter.app.core.ui.theme.Background
import com.dealhunter.app.core.ui.theme.DealHunterShapes
import com.dealhunter.app.core.ui.theme.DealHunterTheme
import com.dealhunter.app.core.ui.theme.SurfaceVariant

@Composable
fun GameCard(
    deal: Deal,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSaved: Boolean = false,
) {
    Card(
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = DealHunterShapes.medium,
        colors = CardDefaults.cardColors(containerColor = SurfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column {
            Box {
                AsyncImage(
                    model = deal.coverUrl,
                    contentDescription = deal.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(DealHunterShapes.medium),
                )
                Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(
                    Brush.verticalGradient(listOf(Color.Transparent, Background.copy(alpha = 0.7f)), startY = 80f)
                ))
                Row(modifier = Modifier.align(Alignment.TopStart).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (deal.isAllTimeLow) DealBadge(BadgeType.ATL)
                    if (deal.isFree) DealBadge(BadgeType.FREE)
                    if (deal.isHotDeal) DealBadge(BadgeType.HOT)
                }
                if (isSaved) {
                    OfflineBadge(compact = true, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp))
                }
            }
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = deal.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    PriceRow(
                        currentPrice = if (deal.isFree) "GRÁTIS" else "R$ ${"%.2f".format(deal.salePrice)}",
                        originalPrice = if (deal.savings > 0) "R$ ${"%.2f".format(deal.normalPrice)}" else null,
                        discountPercent = if (deal.savings > 0) deal.savings else null,
                    )
                    Text(text = deal.storeName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF080B14)
@Composable
private fun GameCardPreview() {
    DealHunterTheme {
        GameCard(
            deal = Deal(id = "1", gameId = "cyberpunk-2077", title = "Cyberpunk 2077", coverUrl = null, salePrice = 29.90, normalPrice = 199.90, savings = 85, storeName = "Steam", storeId = "steam", dealUrl = "", isHotDeal = true, isAllTimeLow = true),
            onClick = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
