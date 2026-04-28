package com.dealhunter.app.feature.gamedetail.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dealhunter.app.core.domain.model.HltbTimes

/**
 * Renders three play-time stats (Main / Main+Sides / 100%) with the matched
 * game name underneath so the user can verify HLTB picked the right entry.
 * Stats with `null` hours are hidden — HLTB returns no community data for that
 * category, which is different from "0 hours".
 */
@Composable
fun HowLongToBeatSection(times: HltbTimes) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.10f))
                .padding(12.dp),
    ) {
        Text(
            text = "Tempo de jogo para finalizar",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.secondary,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StatColumn(
                label = "Principal",
                hours = times.mainHours,
                modifier = Modifier.weight(1f),
            )
            StatColumn(
                label = "+ Extras",
                hours = times.mainPlusHours,
                modifier = Modifier.weight(1f),
            )
            StatColumn(
                label = "100%",
                hours = times.completionistHours,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(8.dp))
        val attribution =
            buildString {
                append("via HLTB: ")
                append(times.matchedName)
                times.releaseYear?.let { append(" · ").append(it) }
            }
        Text(
            text = attribution,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
        )
    }
}

@Composable
private fun StatColumn(
    label: String,
    hours: Double?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = if (hours != null) formatHours(hours) else "—",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color =
                if (hours != null) {
                    MaterialTheme.colorScheme.onBackground
                } else {
                    MaterialTheme.colorScheme.onBackground.copy(alpha = 0.35f)
                },
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
        )
    }
}

private fun formatHours(value: Double): String {
    val rounded = (value * 10).toInt() / 10.0
    // "23h" preferable when value is roughly whole; "1.5h" when fractional matters.
    return if (rounded >= 10.0) "${rounded.toInt()}h" else "${"%.1f".format(rounded)}h"
}
