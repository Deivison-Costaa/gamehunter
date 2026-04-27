package com.dealhunter.app.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.dealhunter.app.core.domain.model.Deal
import com.dealhunter.app.core.ui.theme.Background
import com.dealhunter.app.core.ui.theme.DealHunterShapes
import com.dealhunter.app.core.ui.theme.DealHunterTheme
import com.dealhunter.app.core.ui.theme.PriceCardSmallTextStyle
import com.dealhunter.app.core.ui.theme.PriceCardTextStyle
import com.dealhunter.app.core.ui.theme.SurfaceVariant
import com.dealhunter.app.core.ui.util.PriceFormatter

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
            // ── Image ──────────────────────────────────────────
            Box {
                SubcomposeAsyncImage(
                    model =
                        ImageRequest
                            .Builder(LocalContext.current)
                            .data(deal.coverUrl)
                            .crossfade(true)
                            .build(),
                    contentDescription = deal.title,
                    contentScale = ContentScale.Crop,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(DealHunterShapes.medium)
                            .background(SurfaceVariant),
                    loading = {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .background(SurfaceVariant),
                        )
                    },
                    error = {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .background(SurfaceVariant),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.BrokenImage,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.3f),
                                modifier = Modifier.size(32.dp),
                            )
                        }
                    },
                )
                // Gradient overlay
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Background.copy(alpha = 0.7f)),
                                    startY = 80f,
                                ),
                            ),
                )
                // Badges top-left (HOT, ATL, FREE)
                Row(
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (deal.isAllTimeLow) DealBadge(BadgeType.ATL)
                    if (deal.isFree) DealBadge(BadgeType.FREE)
                    if (deal.isHotDeal) DealBadge(BadgeType.HOT)
                }
                // Discount badge top-right
                if (deal.savings > 0) {
                    PriceTag(
                        price = "-${deal.savings}%",
                        type = PriceTagType.DISCOUNT,
                        modifier =
                            Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp),
                    )
                }
                // Offline badge top-right (below discount if both present)
                if (isSaved) {
                    OfflineBadge(
                        compact = true,
                        modifier =
                            Modifier
                                .align(if (deal.savings > 0) Alignment.BottomEnd else Alignment.TopEnd)
                                .padding(8.dp),
                    )
                }
            }

            // ── Info ───────────────────────────────────────────
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                // Title
                Text(
                    text = deal.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(4.dp))
                // Store
                Text(
                    text = deal.storeName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                // Price: current + original on same line
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (deal.isFree) {
                        PriceTag(price = "GRÁTIS", type = PriceTagType.FREE)
                    } else {
                        PriceTag(
                            price = PriceFormatter.format(deal.salePrice, deal.currency),
                            type = PriceTagType.CURRENT,
                            style = PriceCardTextStyle,
                        )
                        if (deal.savings > 0 && deal.normalPrice > deal.salePrice) {
                            PriceTag(
                                price = PriceFormatter.format(deal.normalPrice, deal.currency),
                                type = PriceTagType.ORIGINAL,
                                style = PriceCardSmallTextStyle,
                            )
                        }
                    }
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
            deal =
                Deal(
                    id = "1",
                    gameId = "cyberpunk-2077",
                    title = "Cyberpunk 2077",
                    coverUrl = null,
                    salePrice = 29.90,
                    normalPrice = 199.90,
                    savings = 85,
                    storeName = "Steam",
                    storeId = "steam",
                    dealUrl = "",
                    isHotDeal = true,
                    isAllTimeLow = true,
                ),
            onClick = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
