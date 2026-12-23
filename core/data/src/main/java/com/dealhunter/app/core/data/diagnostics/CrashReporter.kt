package com.dealhunter.app.core.data.diagnostics

import android.content.Context
import android.os.Build
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Global uncaught-exception handler que persiste o stack trace em [CRASH_LOG_FILE].
 *
 * Motivação: o usuário comum não tem acesso ao logcat. Gravando o trace num arquivo dentro
 * de `filesDir`, conseguimos expô-lo via Settings → Diagnóstico para o usuário compartilhar
 * — fundamental quando o bug só aparece após uso prolongado (cache acumulado, dados Room
 * corrompidos, etc.) e não é reproduzível em fresh install com logcat aberto.
 *
 * O handler delega ao handler original no fim — não suprime o crash, só registra.
 */
object CrashReporter {
    const val CRASH_LOG_FILE = "crash_log.txt"

    /** Pasta própria dentro de `filesDir`: é a única exposta pelo FileProvider (`file_paths.xml`). */
    const val DIAGNOSTICS_DIR = "diagnostics"
    private const val MAX_CRASHES_RETAINED = 5
    internal const val MAX_FILE_BYTES = 256 * 1024
    private val SEPARATOR = "=".repeat(40)

    // Formato pedido: "HH:MM - DD-MM-AAAA" em 24h (HH = 0-23, mm = minutos).
    private val TIMESTAMP_FORMATTER: DateTimeFormatter =
        DateTimeFormatter.ofPattern("HH:mm - dd-MM-yyyy").withZone(ZoneId.systemDefault())

    fun install(context: Context) {
        val appContext = context.applicationContext
        migrateLegacyLog(appContext)
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching { writeCrashEntry(appContext, thread, throwable) }
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun getCrashLogFile(context: Context): File = File(File(context.filesDir, DIAGNOSTICS_DIR), CRASH_LOG_FILE)

    fun readCrashLog(context: Context): String? = readLogFile(getCrashLogFile(context))

    /** Lê o log ignorando qualquer `.tmp` deixado por uma gravação interrompida. */
    internal fun readLogFile(file: File): String? {
        if (!file.exists() || file.length() == 0L) return null
        return runCatching { file.readText() }.getOrNull()
    }

    fun clearCrashLog(context: Context): Boolean {
        val file = getCrashLogFile(context)
        if (!file.exists()) return true
        return runCatching { file.delete() }.getOrDefault(false)
    }

    private fun writeCrashEntry(
        context: Context,
        thread: Thread,
        throwable: Throwable,
    ) {
        val file = getCrashLogFile(context)
        file.parentFile?.mkdirs()
        val existing = readLogFile(file).orEmpty()
        writeAtomically(file, combineEntries(existing, buildEntry(context, thread, throwable)))
    }

    /**
     * Junta o crash novo ao log existente (no máximo [MAX_CRASHES_RETAINED] entradas) e, se passar de
     * [MAX_FILE_BYTES], descarta o **início**: o crash mais recente é o que importa e nunca é cortado.
     */
    internal fun combineEntries(
        existing: String,
        entry: String,
    ): String {
        val rotated = rotateOldest(existing)
        val combined = if (rotated.isBlank()) entry else rotated.trimEnd() + "\n\n" + entry
        return combined.takeLast(MAX_FILE_BYTES)
    }

    /**
     * Grava num arquivo temporário, força a escrita em disco e só então troca pelo definitivo, para
     * que um processo morto no meio da escrita (o caso de um crash) não deixe o log truncado.
     */
    internal fun writeAtomically(
        file: File,
        text: String,
    ) {
        val tmp = File(file.path + ".tmp")
        java.io.FileOutputStream(tmp).use { out ->
            out.write(text.toByteArray(Charsets.UTF_8))
            out.fd.sync()
        }
        java.nio.file.Files.move(
            tmp.toPath(),
            file.toPath(),
            java.nio.file.StandardCopyOption.REPLACE_EXISTING,
            java.nio.file.StandardCopyOption.ATOMIC_MOVE,
        )
    }

    /** Leva o log da versão antiga (`filesDir/crash_log.txt`) para a pasta `diagnostics`. */
    private fun migrateLegacyLog(context: Context) {
        val legacy = File(context.filesDir, CRASH_LOG_FILE)
        if (!legacy.exists()) return
        val target = getCrashLogFile(context)
        runCatching {
            target.parentFile?.mkdirs()
            if (!target.exists()) legacy.copyTo(target)
            legacy.delete()
        }
    }

    private fun rotateOldest(existing: String): String {
        if (existing.isBlank()) return ""
        val blocks =
            existing
                .split("\n$SEPARATOR\n")
                .filter { it.isNotBlank() }
        if (blocks.size < MAX_CRASHES_RETAINED) return existing
        return blocks.takeLast(MAX_CRASHES_RETAINED - 1).joinToString("\n$SEPARATOR\n")
    }

    private fun buildEntry(
        context: Context,
        thread: Thread,
        throwable: Throwable,
    ): String {
        val timestamp = TIMESTAMP_FORMATTER.format(Instant.now())
        val (versionName, versionCode) = readVersionInfo(context)
        return buildString {
            append("\n$SEPARATOR\n")
            append("timestamp: $timestamp\n")
            append("app: $versionName ($versionCode)\n")
            append("device: ${Build.MANUFACTURER} ${Build.MODEL}\n")
            append("android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})\n")
            append("thread: ${thread.name}\n")
            append("\n")
            append(throwable.fullStackTraceString())
        }
    }

    /**
     * Serializa o throwable com **todas** as frames de cada causa/suppressed, sem o "... N more"
     * que `Throwable.stackTraceToString()`/`printStackTrace` usa para colapsar frames comuns ao
     * trace anterior.
     *
     * Motivo: o usuário copia/compartilha o log inteiro como texto para colar adiante — o
     * colapso "... N more" obriga a remontar o trace mentalmente. Aqui imprimimos cada frame
     * de cada nível da cadeia. Um `IdentityHashMap`-backed set guarda contra ciclos de `cause`
     * (mesma proteção que o `printStackTrace` da JVM, que marca `[CIRCULAR REFERENCE]`).
     */
    internal fun Throwable.fullStackTraceString(): String = buildString {
        appendFullTrace(this@fullStackTraceString, this, java.util.Collections.newSetFromMap(java.util.IdentityHashMap()))
    }

    private fun appendFullTrace(
        throwable: Throwable,
        sb: StringBuilder,
        seen: MutableSet<Throwable>,
        indent: String = "",
        caption: String = "",
    ) {
        if (!seen.add(throwable)) {
            sb
                .append(indent)
                .append(caption)
                .append("[CIRCULAR REFERENCE: ")
                .append(throwable)
                .append("]\n")
            return
        }
        sb
            .append(indent)
            .append(caption)
            .append(throwable.toString())
            .append('\n')
        for (element in throwable.stackTrace) {
            sb
                .append(indent)
                .append("\tat ")
                .append(element)
                .append('\n')
        }
        for (suppressed in throwable.suppressed) {
            appendFullTrace(suppressed, sb, seen, "$indent\t", "Suppressed: ")
        }
        throwable.cause?.let { cause ->
            appendFullTrace(cause, sb, seen, indent, "Caused by: ")
        }
    }

    private fun readVersionInfo(context: Context): Pair<String, Long> = runCatching {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        val versionName = info.versionName ?: "?"
        val versionCode =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                info.versionCode.toLong()
            }
        versionName to versionCode
    }.getOrElse {
        "?" to -1L
    }
}
