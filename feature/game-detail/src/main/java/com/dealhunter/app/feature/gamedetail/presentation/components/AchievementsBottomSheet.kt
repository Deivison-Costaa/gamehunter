package com.dealhunter.app.feature.gamedetail.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.dealhunter.app.core.domain.model.AchievementsHighlight
import com.dealhunter.app.core.domain.model.SteamAchievement
import com.dealhunter.app.core.domain.model.SteamAchievements
import com.dealhunter.app.core.ui.components.ShimmerBox

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AchievementsBottomSheet(
    highlight: AchievementsHighlight?,
    fullList: SteamAchievements?,
    isLoading: Boolean,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val total = highlight?.total ?: fullList?.items?.size ?: 0
    var expandedImageUrl by remember { mutableStateOf<String?>(null) }

    // Dialog acima do BottomSheet — renderiza como Popup separado do sistema
    expandedImageUrl?.let { url ->
        AchievementImageDialog(
            url = url,
            onDismiss = { expandedImageUrl = null },
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 16.dp, bottom = 8.dp),
        ) {
            Text(
                text = if (total > 0) "Conquistas ($total)" else "Conquistas",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(16.dp))

            when {
                isLoading -> AchievementsLoading()

                fullList != null -> LazyColumn(modifier = Modifier.weight(1f)) {
                    items(fullList.items, key = { it.apiName }) { achievement ->
                        AchievementItem(achievement) { expandedImageUrl = it }
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                            thickness = 0.5.dp,
                        )
                    }
                }

                highlight != null && highlight.highlighted.isNotEmpty() -> {
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(highlight.highlighted, key = { it.name }) { ach ->
                            AchievementItem(
                                SteamAchievement(
                                    apiName = ach.name,
                                    displayName = ach.name,
                                    description = "",
                                    iconUrl = ach.iconUrl,
                                    iconGrayUrl = "",
                                    hidden = false,
                                ),
                            ) { expandedImageUrl = it }
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                                thickness = 0.5.dp,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Mostrando ${highlight.highlighted.size} de ${highlight.total} conquistas. Verifique sua conexão e tente novamente.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    )
                }

                else -> Text(
                    text = "Não foi possível carregar as conquistas.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                )
            }
        }
    }
}

@Composable
private fun AchievementImageDialog(
    url: String,
    onDismiss: () -> Unit,
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.92f))
                .clickable { onDismiss() },
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = ImageRequest
                    .Builder(LocalContext.current)
                    .data(url)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(240.dp)
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y,
                    ).pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            do {
                                val event = awaitPointerEvent()
                                val zoom = event.calculateZoom()
                                scale = (scale * zoom).coerceIn(1f, 5f)
                                val pan = event.calculatePan()
                                offset = Offset(offset.x + pan.x, offset.y + pan.y)
                            } while (event.changes.any { it.pressed })
                            if (scale <= 1f) {
                                scale = 1f
                                offset = Offset.Zero
                            }
                        }
                    },
                placeholder = ColorPainter(MaterialTheme.colorScheme.surfaceVariant),
            )
        }
    }
}

@Composable
private fun AchievementsLoading() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(6) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ShimmerBox(modifier = Modifier.size(48.dp))
                Spacer(Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    ShimmerBox(height = 14.dp, width = 140.dp)
                    ShimmerBox(height = 12.dp)
                }
                Spacer(Modifier.width(8.dp))
                ShimmerBox(height = 14.dp, width = 44.dp)
            }
        }
    }
}

@Composable
private fun AchievementItem(
    achievement: SteamAchievement,
    onImageClick: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (achievement.iconUrl.isNotBlank()) {
            AsyncImage(
                model = ImageRequest
                    .Builder(LocalContext.current)
                    .data(achievement.iconUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = achievement.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .clickable { onImageClick(achievement.iconUrl) },
                placeholder = ColorPainter(MaterialTheme.colorScheme.surfaceVariant),
                error = ColorPainter(MaterialTheme.colorScheme.surfaceVariant),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(4.dp)),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (achievement.hidden && achievement.displayName.isBlank()) {
                    "Conquista Oculta"
                } else {
                    achievement.displayName
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            when {
                achievement.description.isNotBlank() -> Text(
                    text = achievement.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                )
                achievement.hidden -> Text(
                    text = "Descrição oculta",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                )
            }
        }
        achievement.globalPercent?.let { pct ->
            Spacer(Modifier.width(12.dp))
            Text(
                text = "%.1f%%".format(pct),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.width(48.dp),
            )
        }
    }
}
