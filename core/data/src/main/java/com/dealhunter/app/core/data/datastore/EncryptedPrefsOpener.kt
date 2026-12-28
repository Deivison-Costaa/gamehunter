package com.dealhunter.app.core.data.datastore

import android.content.SharedPreferences
import java.security.GeneralSecurityException

/** Resultado de abrir o armazenamento das chaves: [encrypted] é `false` quando só há memória. */
internal class OpenedPrefs(
    val prefs: SharedPreferences,
    val encrypted: Boolean,
)

/**
 * Abre o `EncryptedSharedPreferences` das chaves de API sem perder chave por engano:
 * - **corrupção real** (chave do Keystore invalidada, keyset ou AEAD ilegível): apaga o arquivo e
 *   tenta uma vez de novo, porque o conteúdo é irrecuperável;
 * - **falha transitória** (I/O, Keystore ocupado): tenta de novo algumas vezes com espera e **não**
 *   apaga nada;
 * - se ainda assim não abrir: devolve armazenamento só em memória. Nunca grava em texto puro.
 */
internal class EncryptedPrefsOpener(
    private val build: () -> SharedPreferences,
    private val deleteStored: () -> Unit,
    private val sleep: (Long) -> Unit = { Thread.sleep(it) },
    private val maxTransientAttempts: Int = 3,
) {
    fun open(): OpenedPrefs {
        var transientFailures = 0
        var deleted = false
        while (true) {
            try {
                return OpenedPrefs(build(), encrypted = true)
            } catch (e: Exception) {
                when {
                    isCorruption(e) && !deleted -> {
                        deleteStored()
                        deleted = true
                    }
                    !isCorruption(e) && ++transientFailures < maxTransientAttempts -> sleep(BACKOFF_MS * transientFailures)
                    else -> return OpenedPrefs(MemorySharedPreferences(), encrypted = false)
                }
            }
        }
    }

    companion object {
        private const val BACKOFF_MS = 200L

        /** Conteúdo ou chave de cifra irrecuperável (AEAD, keyset protobuf, Keystore invalidado). */
        fun isCorruption(error: Throwable): Boolean = generateSequence(error) { it.cause }
            .take(MAX_CAUSE_DEPTH)
            .any { it is GeneralSecurityException || it.javaClass.simpleName == "InvalidProtocolBufferException" }

        private const val MAX_CAUSE_DEPTH = 8
    }
}

/**
 * Copia para o armazenamento cifrado as chaves que ficaram no arquivo `_plain` (gravado por versões
 * antigas quando a cifra falhava) e esvazia o arquivo antigo. Chaves já presentes no cifrado vencem.
 */
internal fun migratePlainPrefs(
    plain: SharedPreferences,
    encrypted: SharedPreferences,
) {
    val entries = plain.all.filterValues { it is String }
    if (entries.isEmpty()) return
    val editor = encrypted.edit()
    entries.forEach { (key, value) -> if (!encrypted.contains(key)) editor.putString(key, value as String) }
    editor.apply()
    plain.edit().clear().apply()
}
