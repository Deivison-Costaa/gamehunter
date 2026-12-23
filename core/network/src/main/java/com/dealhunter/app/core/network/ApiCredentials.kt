package com.dealhunter.app.core.network

/**
 * Normalização das credenciais digitadas ou coladas pelo usuário.
 *
 * Colar uma chave costuma trazer espaço, quebra de linha ou caractere invisível no começo ou no fim.
 * Credencial usada em header HTTP com qualquer um desses caracteres faz o OkHttp lançar
 * `IllegalArgumentException`, que derruba o app em toda chamada.
 */
object ApiCredentials {
    private val invisiveis = setOf('\u200B', '\u200C', '\u200D', '\u2060', '\uFEFF')

    /** Remove espaços, quebras de linha, caracteres de controle e caracteres invisíveis (zero-width, BOM). */
    fun sanitize(raw: String): String = raw.filterNot { it.isWhitespace() || it.isISOControl() || it in invisiveis }

    /** `true` se o valor é ASCII imprimível sem espaço, ou seja, pode ir num header HTTP. */
    fun isHeaderSafe(value: String): Boolean = value.isNotEmpty() && value.all { it in '\u0021'..'\u007E' }
}
