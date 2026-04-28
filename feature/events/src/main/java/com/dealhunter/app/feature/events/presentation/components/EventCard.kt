package com.dealhunter.app.feature.events.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dealhunter.app.core.domain.model.SaleEvent
import com.dealhunter.app.core.domain.model.SaleEventStatus
import com.dealhunter.app.core.ui.theme.OnSurfaceVariant
import com.dealhunter.app.core.ui.theme.Outline
import com.dealhunter.app.core.ui.theme.Primary
import com.dealhunter.app.core.ui.theme.SurfaceContainer
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DAY_MONTH = DateTimeFormatter.ofPattern("d 'de' MMM", Locale("pt", "BR"))

@Composable
fun EventCard(
    event: SaleEvent,
    now: Instant,
    modifier: Modifier = Modifier,
) {
    val status = event.status(now)
    val highlight = event.isMajor && status != SaleEventStatus.RECENT
    val borderColor = if (highlight) Primary else Outline

    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, borderColor, RoundedCornerShape(14.dp)),
        color = SurfaceContainer,
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            EmojiBadge(event.emoji, highlight)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = event.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = formatRange(event),
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariant,
                )
            }
            StatusPill(status)
        }
    }
}

@Composable
private fun EmojiBadge(
    emoji: String,
    highlight: Boolean,
) {
    Box(
        modifier =
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (highlight) Primary.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.04f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = emoji.ifEmpty { "📅" },
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

@Composable
private fun StatusPill(status: SaleEventStatus) {
    val (label, color) =
        when (status) {
            SaleEventStatus.ONGOING -> "🟢 Em andamento" to Primary
            SaleEventStatus.UPCOMING -> "⏳ Em breve" to OnSurfaceVariant
            SaleEventStatus.RECENT -> "✅ Encerrado" to OnSurfaceVariant
        }
    Box(
        modifier =
            Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(color.copy(alpha = 0.14f))
                .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Medium,
        )
    }
}

private fun formatRange(event: SaleEvent): String {
    val zone = ZoneId.systemDefault()
    val start = event.startDate.atZone(zone).format(DAY_MONTH)
    val end = event.endDate.atZone(zone).format(DAY_MONTH)
    return "$start → $end"
}
