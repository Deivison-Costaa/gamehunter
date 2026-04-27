package com.dealhunter.app.core.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dealhunter.app.core.ui.theme.BadgeOffline
import com.dealhunter.app.core.ui.theme.DealHunterTheme
import com.dealhunter.app.core.ui.theme.InterFamily
import com.dealhunter.app.core.ui.theme.PillShape

@Composable
fun OfflineBadge(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "offline_pulse")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "offline_alpha",
    )
    Row(
        modifier =
            modifier
                .alpha(alpha)
                .clip(PillShape)
                .background(BadgeOffline.copy(alpha = 0.2f))
                .padding(horizontal = if (compact) 6.dp else 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.CloudDone,
            contentDescription = "Salvo offline",
            tint = BadgeOffline,
            modifier = Modifier.size(if (compact) 12.dp else 14.dp),
        )
        if (!compact) {
            Text(text = "  Salvo", color = BadgeOffline, fontFamily = InterFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp)
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF080B14)
@Composable
private fun OfflineBadgePreview() {
    DealHunterTheme { Row(Modifier.padding(16.dp)) { OfflineBadge() } }
}
