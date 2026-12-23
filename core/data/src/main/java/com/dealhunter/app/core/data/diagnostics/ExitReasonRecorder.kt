package com.dealhunter.app.core.data.diagnostics

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * ANR e crash nativo (ExoPlayer/MediaCodec) não passam pelo `UncaughtExceptionHandler`, então o log de crash
 * nunca os via. No início do app, lê os motivos de saída dos processos anteriores
 * (`getHistoricalProcessExitReasons`, Android 11+) e grava no log de crash os que ainda não foram registrados.
 */
object ExitReasonRecorder {
    private const val PREFS = "diagnostics_exit_reasons"
    private const val KEY_LAST_SEEN = "last_seen_timestamp"
    private const val MAX_QUERIED = 10

    fun record(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val lastSeen = prefs.getLong(KEY_LAST_SEEN, 0L)
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val exits = am.getHistoricalProcessExitReasons(context.packageName, 0, MAX_QUERIED)
        val fresh = exits.filter { it.timestamp > lastSeen }
        if (fresh.isEmpty()) return
        fresh.sortedBy { it.timestamp }.forEach { info ->
            val label = labelFor(info.reason) ?: return@forEach
            CrashReporter.appendEntry(context, formatEntry(label, info.timestamp, info.description, ZoneId.systemDefault()))
        }
        prefs.edit().putLong(KEY_LAST_SEEN, fresh.maxOf { it.timestamp }).apply()
    }

    /** Só os motivos que indicam falha do app; saída normal, usuário ou falta de memória do sistema ficam de fora. */
    internal fun labelFor(reason: Int): String? = when (reason) {
        ApplicationExitInfo.REASON_ANR -> "ANR (app não respondeu)"
        ApplicationExitInfo.REASON_CRASH_NATIVE -> "crash nativo"
        ApplicationExitInfo.REASON_INITIALIZATION_FAILURE -> "falha ao iniciar"
        ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "uso excessivo de recursos"
        else -> null
    }

    internal fun formatEntry(
        label: String,
        timestampMillis: Long,
        description: String?,
        zone: ZoneId,
    ): String {
        val moment = DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(Instant.ofEpochMilli(timestampMillis).atZone(zone))
        return buildString {
            append("\n").append("=".repeat(40)).append("\n")
            append("timestamp: ").append(moment).append("\n")
            append("saída anterior do processo: ").append(label).append("\n")
            if (!description.isNullOrBlank()) append("detalhe: ").append(LogBuffer.redact(description)).append("\n")
        }
    }
}
