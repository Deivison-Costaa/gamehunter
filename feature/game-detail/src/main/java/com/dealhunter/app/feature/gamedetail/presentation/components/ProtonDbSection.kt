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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dealhunter.app.core.domain.model.ProtonDbReport
import com.dealhunter.app.core.domain.model.ProtonTier

/**
 * Renders the ProtonDB Steam Deck compatibility tier with a localized label.
 * Mirrors the visual treatment of [HowLongToBeatSection] so the two extra
 * pieces of metadata (playtime, compatibility) feel like siblings on the
 * detail screen.
 */
@Composable
fun ProtonDbSection(report: ProtonDbReport) {
    val tierColor = tierColor(report.tier)
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(tierColor.copy(alpha = 0.12f))
                .padding(12.dp),
    ) {
        Text(
            text = "Compatibilidade Steam Deck",
            style = MaterialTheme.typography.labelMedium,
            color = tierColor,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tierLabel(report.tier),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tierColor,
                )
                Text(
                    text = reportSubtitle(report.total),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "via ProtonDB",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
        )
    }
}

private fun tierLabel(tier: ProtonTier): String = when (tier) {
    ProtonTier.PLATINUM -> "Roda perfeitamente"
    ProtonTier.GOLD -> "Roda bem"
    ProtonTier.SILVER -> "Roda OK"
    ProtonTier.BRONZE -> "Roda com problemas"
    ProtonTier.BORKED -> "Não roda"
    ProtonTier.PENDING -> "Sem reports suficientes"
}

private fun reportSubtitle(total: Int): String = when (total) {
    0 -> "Sem relatórios na comunidade"
    1 -> "Baseado em 1 relatório"
    else -> "Baseado em $total relatórios"
}

@Composable
private fun tierColor(tier: ProtonTier): Color = when (tier) {
    ProtonTier.PLATINUM -> Color(0xFF4FA8E0)
    ProtonTier.GOLD -> Color(0xFFCFB53B)
    ProtonTier.SILVER -> Color(0xFFA8A8A8)
    ProtonTier.BRONZE -> Color(0xFFCD7F32)
    ProtonTier.BORKED -> MaterialTheme.colorScheme.error
    ProtonTier.PENDING -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
}
