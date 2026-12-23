package com.dealhunter.app.core.domain.repository

/** Resultado de uma importação: nada do que já existia é apagado ou sobrescrito. */
data class BackupImportResult(
    val gamesAdded: Int,
    val gamesSkipped: Int,
    val alertsAdded: Int,
)

/** Arquivo ilegível, corrompido ou de uma versão que este app não entende. */
class InvalidBackupException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

/**
 * Exportação e importação dos dados do usuário (Minha Lista, notas e alertas de preço) num arquivo
 * JSON versionado. Preços não vão no arquivo: o app os busca de novo depois de importar.
 */
interface UserDataBackupRepository {
    suspend fun exportJson(): String

    /** @throws InvalidBackupException se o arquivo for inválido; nesse caso nada é gravado. */
    suspend fun importJson(json: String): BackupImportResult
}
