package com.dealhunter.app.core.data.diagnostics

import timber.log.Timber
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

/**
 * Buffer circular, só em memória, dos últimos avisos e erros do app (Timber W/E). Em release o app não
 * tinha nenhum log; com isto o "Compartilhar diagnóstico" e o log de crash mostram o que aconteceu
 * logo antes (ex.: um 401 da ITAD ou um parse quebrado por mudança de API).
 *
 * Nada sai do aparelho sozinho: o conteúdo só é compartilhado se o usuário tocar em Compartilhar.
 * Mensagens passam por [redact] antes de entrar, para que chaves de API nunca fiquem no buffer.
 */
object LogBuffer {
    const val CAPACITY = 200
    internal const val MAX_LINE_CHARS = 600

    private val lines = ArrayDeque<String>(CAPACITY)

    fun record(
        priority: Int,
        tag: String?,
        message: String,
        throwable: Throwable?,
        now: OffsetDateTime = OffsetDateTime.now(),
    ) {
        val level = if (priority >= PRIORITY_ERROR) "E" else "W"
        val text = buildString {
            append(DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(now))
            append(' ')
                .append(level)
                .append('/')
                .append(tag ?: "app")
                .append(": ")
            append(message)
            if (throwable != null) append(" | ").append(throwable.javaClass.simpleName).append(": ").append(throwable.message)
        }
        add(redact(text).replace('\n', ' ').take(MAX_LINE_CHARS))
    }

    internal fun add(line: String) {
        synchronized(lines) {
            if (lines.size == CAPACITY) lines.removeFirst()
            lines.addLast(line)
        }
    }

    fun snapshot(): List<String> = synchronized(lines) { lines.toList() }

    fun clear() {
        synchronized(lines) { lines.clear() }
    }

    private const val SECRET_NAMES =
        "api[_-]?key|apikey|access[_-]?token|refresh[_-]?token|client[_-]?secret|secret|password|passwd|authorization|token|key"
    private val SECRET_PAIR = Regex("""(?i)\b($SECRET_NAMES)(["']?\s*[=:]\s*["']?)[^\s&"',;}]+""")
    private val QUERY_SECRET = Regex("""(?i)([?&](?:key|api_key|apikey|token|access_token|client_secret)=)[^&\s]+""")
    private val BEARER = Regex("""(?i)\b(bearer|basic)\s+[A-Za-z0-9._~+/=-]+""")

    /** Troca valores que parecem segredo por `***`. Conservador: prefere esconder demais a vazar uma chave. */
    fun redact(text: String): String = text
        .replace(QUERY_SECRET) { "${it.groupValues[1]}***" }
        .replace(BEARER) { "${it.groupValues[1]} ***" }
        .replace(SECRET_PAIR) { "${it.groupValues[1]}${it.groupValues[2]}***" }

    private const val PRIORITY_ERROR = 6

    /** Árvore do Timber que alimenta o buffer com avisos e erros, também em release. */
    class Tree : Timber.Tree() {
        override fun isLoggable(
            tag: String?,
            priority: Int,
        ): Boolean = priority >= PRIORITY_WARN

        override fun log(
            priority: Int,
            tag: String?,
            message: String,
            t: Throwable?,
        ) {
            record(priority, tag, message, t)
        }
    }

    private const val PRIORITY_WARN = 5
}
