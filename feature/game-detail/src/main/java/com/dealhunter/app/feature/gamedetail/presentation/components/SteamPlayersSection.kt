package com.dealhunter.app.feature.gamedetail.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dealhunter.app.core.domain.model.SteamPlayerStats

@Composable
fun SteamPlayersSection(stats: SteamPlayerStats) {
    val steamBlue = Color(0xFF66C0F4)
    val hasPeaks = stats.peak24h != null || stats.peak30d != null || stats.peakAllTime != null
    val hasTimedPeaks = stats.peak24h != null || stats.peak30d != null

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(steamBlue.copy(alpha = 0.12f))
                .padding(12.dp),
    ) {
        Text(
            text = "Jogadores online",
            style = MaterialTheme.typography.labelMedium,
            color = steamBlue,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "${formatCompact(stats.playersNow)} jogando agora",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = steamBlue,
        )
        if (hasTimedPeaks) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = peaksLabel(stats.peak24h, stats.peak30d),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
            )
        }
        val peakAllTime = stats.peakAllTime
        if (peakAllTime != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Máximo histórico: ${formatCompact(peakAllTime)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (hasPeaks) "via Steam · SteamCharts" else "via Steam",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
        )
    }
}

private fun peaksLabel(
    peak24h: Int?,
    peak30d: Int?,
): String {
    val parts = mutableListOf<String>()
    if (peak24h != null) parts += "Pico 24h: ${formatCompact(peak24h)}"
    if (peak30d != null) parts += "Pico 30d: ${formatCompact(peak30d)}"
    return parts.joinToString(" · ")
}

private fun formatCompact(value: Int): String = when {
    value >= 1_000_000 -> "%.1f mi".format(value / 1_000_000.0).replace('.', ',')
    value >= 10_000 -> "${value / 1_000} mil"
    value >= 1_000 -> "%.1f mil".format(value / 1_000.0).replace('.', ',')
    else -> value.toString()
}
