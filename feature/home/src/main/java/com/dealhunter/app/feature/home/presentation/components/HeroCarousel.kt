package com.dealhunter.app.feature.home.presentation.components

import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.dealhunter.app.core.domain.model.Deal
import com.dealhunter.app.core.ui.components.BadgeType
import com.dealhunter.app.core.ui.components.DealBadge
import com.dealhunter.app.core.ui.theme.SurfaceVariant
import com.dealhunter.app.core.ui.util.PriceFormatter
import kotlinx.coroutines.delay

@Composable
fun HeroCarousel(
    deals: List<Deal>,
    onDealClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (deals.isEmpty()) return

    // Large virtual page count for infinite circular scrolling
    val virtualPageCount = deals.size * 1000
    val startPage = (virtualPageCount / 2) - ((virtualPageCount / 2) % deals.size)
    val pagerState =
        rememberPagerState(
            initialPage = startPage,
            pageCount = { virtualPageCount },
        )

    // O avanço automático atrapalha quem usa leitor de tela (a página muda sob o foco) e quem está
    // arrastando o carrossel: nesses casos fica parado e o usuário navega manualmente.
    val isDragged by pagerState.interactionSource.collectIsDraggedAsState()
    val touchExploration = rememberTouchExplorationEnabled()
    LaunchedEffect(pagerState, isDragged, touchExploration) {
        if (isDragged || touchExploration) return@LaunchedEffect
        while (true) {
            delay(4_000)
            pagerState.animateScrollToPage((pagerState.currentPage + 1) % virtualPageCount)
        }
    }

    Column(modifier = modifier) {
        HorizontalPager(
            state = pagerState,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(220.dp),
        ) { page ->
            val realIndex = page % deals.size
            HeroCard(
                deal = deals[realIndex],
                onClick = { onDealClick(deals[realIndex].gameId) },
            )
        }
        // Page indicators
        val currentRealIndex = pagerState.currentPage % deals.size
        Row(
            modifier =
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 8.dp),
        ) {
            repeat(deals.size) { index ->
                Box(
                    modifier =
                        Modifier
                            .padding(horizontal = 3.dp)
                            .size(if (index == currentRealIndex) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (index == currentRealIndex) {
                                    Color(0xFF00E5C8)
                                } else {
                                    Color.White.copy(alpha = 0.3f)
                                },
                            ),
                )
            }
        }
    }
}

@Composable
private fun HeroCard(
    deal: Deal,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Box(Modifier.fillMaxSize()) {
            var imageFailed by remember(deal.coverUrl) { mutableStateOf(false) }
            AsyncImage(
                model =
                    ImageRequest
                        .Builder(LocalContext.current)
                        .data(deal.coverUrl)
                        .crossfade(true)
                        .build(),
                contentDescription = deal.title,
                contentScale = ContentScale.Crop,
                placeholder = ColorPainter(SurfaceVariant),
                error = ColorPainter(SurfaceVariant),
                onError = { imageFailed = true },
                modifier = Modifier.fillMaxSize(),
            )
            if (imageFailed) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.BrokenImage,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.3f),
                        modifier = Modifier.size(48.dp),
                    )
                }
            }
            // Gradient overlay
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)),
                                startY = 60f,
                            ),
                        ),
            )
            // Badges top-left
            Row(
                modifier =
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (deal.isAllTimeLow) DealBadge(BadgeType.ATL)
                if (deal.isFree) DealBadge(BadgeType.FREE)
                if (deal.isHotDeal) DealBadge(BadgeType.HOT)
            }
            // Info bottom
            Column(
                modifier =
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp),
            ) {
                Text(
                    text = deal.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (deal.savings > 0) {
                        Text(
                            text = "-${deal.savings}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF00E5C8),
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = if (deal.isFree) "GRÁTIS" else PriceFormatter.format(deal.salePrice, deal.currency),
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = deal.storeName,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.7f),
                    )
                }
            }
        }
    }
}

/** `true` enquanto um leitor de tela com exploração por toque (TalkBack) estiver ativo. */
@Composable
private fun rememberTouchExplorationEnabled(): Boolean {
    val context = LocalContext.current
    val manager = remember(context) { context.getSystemService(AccessibilityManager::class.java) }
    var enabled by remember(manager) { mutableStateOf(manager?.isTouchExplorationEnabled == true) }
    DisposableEffect(manager) {
        val listener = AccessibilityManager.TouchExplorationStateChangeListener { enabled = it }
        manager?.addTouchExplorationStateChangeListener(listener)
        onDispose { manager?.removeTouchExplorationStateChangeListener(listener) }
    }
    return enabled
}
