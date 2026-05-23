package com.dealhunter.app.core.ui.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.widget.Toast
import androidx.compose.ui.platform.UriHandler

/**
 * Abre um URI e mostra um Toast caso nenhum app esteja disponível para tratá-lo
 * (ex: device sem navegador em emuladores ou ROMs muito limitadas).
 */
fun UriHandler.openUriSafe(
    context: Context,
    uri: String,
) {
    try {
        openUri(uri)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Não foi possível abrir o link", Toast.LENGTH_SHORT).show()
    } catch (_: Exception) {
        Toast.makeText(context, "Não foi possível abrir o link", Toast.LENGTH_SHORT).show()
    }
}
