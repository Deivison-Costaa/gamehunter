package com.dealhunter.app.core.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dealhunter.app.core.ui.theme.DealHunterShapes
import com.dealhunter.app.core.ui.theme.DealHunterTheme
import com.dealhunter.app.core.ui.theme.Outline
import com.dealhunter.app.core.ui.theme.SurfaceVariant

@Composable
fun shimmerBrush(): Brush {
    val shimmerColors = listOf(SurfaceVariant, Outline.copy(alpha = 0.8f), SurfaceVariant)
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1400f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 1000, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmer_translate",
    )
    return Brush.linearGradient(colors = shimmerColors, start = Offset.Zero, end = Offset(translateAnim, translateAnim))
}

@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    height: Dp = 16.dp,
    width: Dp? = null,
) {
    val brush = shimmerBrush()
    Box(
        modifier =
            modifier
                .then(if (width != null) Modifier.width(width) else Modifier.fillMaxWidth())
                .height(height)
                .clip(DealHunterShapes.small)
                .background(brush),
    )
}

@Composable
fun GameCardSkeleton(modifier: Modifier = Modifier) {
    val brush = shimmerBrush()
    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .clip(DealHunterShapes.medium)
                .background(brush),
        )
        Spacer(Modifier.height(8.dp))
        ShimmerBox(height = 16.dp, modifier = Modifier.fillMaxWidth(0.8f))
        Spacer(Modifier.height(4.dp))
        ShimmerBox(height = 14.dp, modifier = Modifier.fillMaxWidth(0.5f))
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF080B14)
@Composable
private fun ShimmerPreview() {
    DealHunterTheme { Column(Modifier.padding(16.dp)) { GameCardSkeleton() } }
}
