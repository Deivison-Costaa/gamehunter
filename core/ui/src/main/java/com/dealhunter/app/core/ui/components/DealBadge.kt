package com.dealhunter.app.core.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dealhunter.app.core.ui.theme.BadgeATL
import com.dealhunter.app.core.ui.theme.BadgeFree
import com.dealhunter.app.core.ui.theme.BadgeHot
import com.dealhunter.app.core.ui.theme.DealHunterTheme
import com.dealhunter.app.core.ui.theme.InterFamily
import com.dealhunter.app.core.ui.theme.PillShape

enum class BadgeType { ATL, FREE, HOT }

@Composable
fun DealBadge(
    type: BadgeType,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "badge_anim")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "badge_alpha",
    )
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (type == BadgeType.HOT) 1.08f else 1f,
        animationSpec = infiniteRepeatable(tween(600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "badge_scale",
    )
    val (label, background) =
        when (type) {
            BadgeType.ATL -> "ATL" to Brush.horizontalGradient(listOf(BadgeATL.copy(alpha = alpha), BadgeATL.copy(alpha = alpha * 0.6f)))
            BadgeType.FREE -> "FREE" to Brush.horizontalGradient(listOf(BadgeFree.copy(alpha = alpha), BadgeFree.copy(alpha = alpha * 0.6f)))
            BadgeType.HOT -> "HOT" to Brush.horizontalGradient(listOf(BadgeHot.copy(alpha = alpha), Color(0xFFFF8C00).copy(alpha = alpha * 0.8f)))
        }
    Text(
        text = label,
        color = Color(0xFF080B14),
        fontFamily = InterFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        letterSpacing = 0.5.sp,
        modifier = modifier
            .scale(scale)
            .clip(PillShape)
            .background(background)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF080B14)
@Composable
private fun DealBadgePreview() {
    DealHunterTheme {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            DealBadge(BadgeType.ATL)
            DealBadge(BadgeType.FREE)
            DealBadge(BadgeType.HOT)
        }
    }
}
