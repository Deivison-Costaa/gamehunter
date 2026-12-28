package com.dealhunter.app.core.ui.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.widget.Toast
import androidx.compose.ui.platform.UriHandler

/**
 * `true` só para links web (`http` e `https`). URLs vêm de APIs de terceiros e o `UriHandler`
 * dispara `ACTION_VIEW` para qualquer esquema: `intent:`, `file:`, `content:` ou `javascript:`
 * não podem passar por aqui.
 */
fun isSafeWebUrl(url: String?): Boolean {
    val value = url?.trim()?.lowercase().orEmpty()
    return (value.startsWith("https://") && value.length > "https://".length) ||
        (value.startsWith("http://") && value.length > "http://".length)
}

/**
 * Abre um link web e mostra um Toast caso nenhum app esteja disponível para tratá-lo
 * (ex: device sem navegador em emuladores ou ROMs muito limitadas). Esquemas que não
 * sejam `http`/`https` são recusados.
 */
fun UriHandler.openUriSafe(
    context: Context,
    uri: String,
) {
    if (!isSafeWebUrl(uri)) {
        Toast.makeText(context, "Não foi possível abrir o link", Toast.LENGTH_SHORT).show()
        return
    }
    try {
        openUri(uri)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Não foi possível abrir o link", Toast.LENGTH_SHORT).show()
    } catch (_: Exception) {
        Toast.makeText(context, "Não foi possível abrir o link", Toast.LENGTH_SHORT).show()
    }
}

/** Como [openUriSafe], mas sem aviso: para botões em que a falha em abrir o link pode ser silenciosa. */
fun UriHandler.openWebUri(uri: String) {
    if (!isSafeWebUrl(uri)) return
    runCatching { openUri(uri) }
}
