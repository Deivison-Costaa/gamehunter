package com.dealhunter.app.feature.settings.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.dealhunter.app.core.data.datastore.AlertRunResult
import com.dealhunter.app.core.data.datastore.AlertRunStatus
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val formatoHorario: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm", Locale("pt", "BR")).withZone(ZoneId.systemDefault())

private fun horario(millis: Long): String = formatoHorario.format(Instant.ofEpochMilli(millis))

/** Resumo da última verificação de alertas, para o usuário saber se o monitoramento está funcionando. */
@Composable
fun AlertRunStatusCard(
    status: AlertRunStatus,
    stale: Boolean,
    modifier: Modifier = Modifier,
) {
    val alerta = stale || status.result == AlertRunResult.FAILED
    Card(
        modifier = modifier.fillMaxWidth(),
        colors =
            CardDefaults.cardColors(
                containerColor = if (alerta) Color(0xFF3A2A1B) else MaterialTheme.colorScheme.surfaceVariant,
            ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Última verificação de preços",
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(Modifier.height(4.dp))
            if (status.lastRunAt == 0L) {
                Text(
                    text = "Ainda não houve nenhuma verificação neste aparelho.",
                    style = MaterialTheme.typography.bodySmall,
                )
                return@Column
            }
            Text(text = "Rodou em ${horario(status.lastRunAt)}", style = MaterialTheme.typography.bodySmall)
            Text(text = resultado(status), style = MaterialTheme.typography.bodySmall)
            if (status.result != AlertRunResult.FAILED) {
                Text(
                    text = "${status.gamesChecked} jogos verificados, ${status.alertsFound} alertas encontrados",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (status.lastSuccessfulRunAt != 0L) {
                Text(
                    text = "Última verificação completa: ${horario(status.lastSuccessfulRunAt)}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (stale) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Faz tempo que a verificação não conclui. Confira a otimização de bateria e a conexão.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

private fun resultado(status: AlertRunStatus): String = when (status.result) {
    AlertRunResult.OK -> "Resultado: concluída"
    AlertRunResult.PARTIAL -> {
        val concluidos = status.batchesTotal - status.batchesFailed
        "Resultado: parcial ($concluidos de ${status.batchesTotal} lotes), nova tentativa em breve"
    }
    AlertRunResult.FAILED -> "Resultado: falhou${status.failureReason?.let { " ($it)" }.orEmpty()}"
    AlertRunResult.NONE -> "Resultado: sem registro"
}
