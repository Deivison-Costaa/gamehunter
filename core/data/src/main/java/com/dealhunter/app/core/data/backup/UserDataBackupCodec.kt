package com.dealhunter.app.core.data.backup

import com.dealhunter.app.core.domain.repository.InvalidBackupException
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Formato do arquivo de exportação. `version` só sobe quando o formato muda de forma incompatível. */
@Serializable
data class UserDataBackup(
    val app: String = APP_ID,
    val version: Int = CURRENT_VERSION,
    val exportedAt: Long = 0L,
    val games: List<BackupGame> = emptyList(),
    val alerts: List<BackupAlert> = emptyList(),
) {
    companion object {
        const val APP_ID = "gamehunter"
        const val CURRENT_VERSION = 1
    }
}

@Serializable
data class BackupGame(
    val gameId: String,
    val title: String,
    val coverUrl: String? = null,
    val developer: String = "",
    val note: String = "",
    val tags: List<String> = emptyList(),
    val savedAt: Long = 0L,
    val ignoreKeyshopFromBestPrice: Boolean = false,
)

@Serializable
data class BackupAlert(
    val gameId: String,
    val type: String,
    val threshold: Double,
    val storeIds: List<Int> = emptyList(),
    val enabled: Boolean = true,
)

/** Leitura e escrita do arquivo, com toda a validação: arquivo inválido nunca chega ao banco. */
object UserDataBackupCodec {
    const val MAX_ENTRIES = 5_000
    private const val NOT_A_BACKUP = "O arquivo não é um backup do GameHunter."
    private val ALERT_TYPES = setOf("PERCENTAGE", "MAX_PRICE")

    private val json =
        Json {
            ignoreUnknownKeys = true
            prettyPrint = true
            encodeDefaults = true
        }

    fun encode(backup: UserDataBackup): String = json.encodeToString(UserDataBackup.serializer(), backup)

    fun decode(text: String): UserDataBackup {
        val backup =
            try {
                json.decodeFromString(UserDataBackup.serializer(), text)
            } catch (e: SerializationException) {
                throw InvalidBackupException(NOT_A_BACKUP, e)
            } catch (e: IllegalArgumentException) {
                throw InvalidBackupException(NOT_A_BACKUP, e)
            }
        validate(backup)
        return backup
    }

    private fun validate(b: UserDataBackup) {
        problem(b)?.let { throw InvalidBackupException(it) }
    }

    /** Primeiro problema encontrado no conteúdo, em português para ir direto à tela; `null` se está tudo certo. */
    private fun problem(b: UserDataBackup): String? = when {
        b.app != UserDataBackup.APP_ID -> NOT_A_BACKUP
        b.version < 1 -> "Versão de backup inválida."
        b.version > UserDataBackup.CURRENT_VERSION ->
            "Este backup é de uma versão mais nova do app. Atualize o GameHunter para importá-lo."
        b.games.size > MAX_ENTRIES || b.alerts.size > MAX_ENTRIES -> "O backup tem itens demais para importar."
        b.games.any { it.gameId.isBlank() || it.title.isBlank() } -> "Há um jogo sem identificador ou título."
        b.alerts.any { it.gameId.isBlank() } -> "Há um alerta sem jogo."
        else -> b.alerts.firstNotNullOfOrNull(::alertProblem)
    }

    private fun alertProblem(a: BackupAlert): String? = when {
        a.type !in ALERT_TYPES -> "Tipo de alerta desconhecido: ${a.type}."
        !a.threshold.isFinite() || a.threshold < 0.0 -> "Valor de alerta inválido."
        a.type == "PERCENTAGE" && a.threshold > 100.0 -> "Percentual de alerta inválido."
        else -> null
    }
}
