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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dealhunter.app.core.domain.model.TwitchStreamsSummary
import com.dealhunter.app.core.ui.util.openWebUri
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Card "Ao vivo no Twitch" — exibe contagem de canais e viewers totais com
 * botão pra abrir o diretório do jogo no Twitch.
 *
 * Visual: paleta roxo Twitch (#9146FF) com alpha baixo no background, mesma
 * forma de [ProtonDbSection] pra sinalizar parentesco visual.
 */
@Composable
fun TwitchStreamsSection(summary: TwitchStreamsSummary) {
    val twitchPurple = Color(0xFF9146FF)
    val uriHandler = LocalUriHandler.current
    val directoryUrl = remember(summary.gameName) { buildDirectoryUrl(summary.gameName) }

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(twitchPurple.copy(alpha = 0.12f))
                .padding(12.dp),
    ) {
        Text(
            text = "Ao vivo no Twitch",
            style = MaterialTheme.typography.labelMedium,
            color = twitchPurple,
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
                    text = streamCountLabel(summary.streamCount),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = twitchPurple,
                )
                Text(
                    text = viewerCountLabel(summary.totalViewers),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                )
            }
            OutlinedButton(
                onClick = { uriHandler.openWebUri(directoryUrl) },
            ) {
                Text("Ver no Twitch")
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "via Twitch Helix",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
        )
    }
}

private fun streamCountLabel(count: Int): String = when (count) {
    1 -> "1 canal ao vivo"
    in 2..99 -> "$count canais ao vivo"
    else -> "100+ canais ao vivo"
}

private fun viewerCountLabel(viewers: Int): String {
    val formatted = formatCompact(viewers)
    return when (viewers) {
        0 -> "Ninguém assistindo agora"
        1 -> "1 pessoa assistindo"
        else -> "$formatted assistindo"
    }
}

/**
 * Formato curto pt-BR: 4_200 → "4,2 mil"; 1_500_000 → "1,5 mi".
 * Mantido local pra evitar dependência cruzada com util de outro módulo.
 */
private fun formatCompact(value: Int): String = when {
    value >= 1_000_000 -> "%.1f mi".format(value / 1_000_000.0).replace('.', ',')
    value >= 10_000 -> "${value / 1_000} mil"
    value >= 1_000 -> "%.1f mil".format(value / 1_000.0).replace('.', ',')
    else -> value.toString()
}

private fun buildDirectoryUrl(gameName: String): String {
    val encoded = URLEncoder.encode(gameName, StandardCharsets.UTF_8.name()).replace("+", "%20")
    return "https://www.twitch.tv/directory/category/$encoded"
}
