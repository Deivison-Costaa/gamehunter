package com.dealhunter.app.core.data.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CrashReporterTest {
    @get:Rule
    val pasta = TemporaryFolder()

    private val collapseMarker = Regex("""\.\.\. \d+ more""")

    @Test
    fun `expande causas sem colapsar frames em more`() = with(CrashReporter) {
        val cause = RuntimeException("causa raiz")
        val wrapper = IllegalStateException("wrapper", cause)

        val full = wrapper.fullStackTraceString()

        // O ponto central do fix: nada de "... N more" — o usuário cola o texto inteiro.
        assertFalse("não deve colapsar frames", collapseMarker.containsMatchIn(full))
        assertTrue(full.contains("java.lang.IllegalStateException: wrapper"))
        assertTrue(full.contains("Caused by: java.lang.RuntimeException: causa raiz"))
        // A causa precisa ter suas próprias frames expandidas, não só a linha "Caused by:".
        val causedByIndex = full.indexOf("Caused by:")
        assertTrue(full.substring(causedByIndex).contains("\tat "))
    }

    @Test
    fun `suppressed exceptions sao incluidos`() = with(CrashReporter) {
        val main = RuntimeException("principal")
        main.addSuppressed(IllegalArgumentException("suprimida"))

        val full = main.fullStackTraceString()

        assertTrue(full.contains("Suppressed: java.lang.IllegalArgumentException: suprimida"))
    }

    @Test
    fun `ciclo de causa nao causa recursao infinita`() = with(CrashReporter) {
        val a = RuntimeException("a")
        val b = RuntimeException("b", a)
        a.initCause(b) // a -> b -> a

        val full = b.fullStackTraceString()

        assertTrue(full.contains("CIRCULAR REFERENCE"))
    }

    private fun entrada(n: Int) = "\n${"=".repeat(40)}\ntimestamp: $n\n\nCrash $n\n"

    @Test
    fun `o crash mais recente sobrevive ao limite de tamanho`() = with(CrashReporter) {
        val antigo = "x".repeat(CrashReporter.MAX_FILE_BYTES)
        val novo = entrada(99)

        val resultado = combineEntries(antigo, novo)

        assertEquals(CrashReporter.MAX_FILE_BYTES, resultado.length)
        assertTrue("o crash novo deve estar inteiro no fim", resultado.endsWith(novo.trimEnd()) || resultado.endsWith(novo))
    }

    @Test
    fun `mantem no maximo cinco crashes e descarta o mais antigo`() = with(CrashReporter) {
        var log = ""
        (1..7).forEach { log = combineEntries(log, entrada(it)) }

        assertFalse(log.contains("Crash 1\n"))
        assertFalse(log.contains("Crash 2\n"))
        assertTrue(log.contains("Crash 3\n"))
        assertTrue(log.contains("Crash 7\n"))
    }

    @Test
    fun `gravacao atomica substitui o arquivo e nao deixa temporario`() = with(CrashReporter) {
        val arquivo = pasta.newFile("crash_log.txt").apply { writeText("antigo") }

        writeAtomically(arquivo, "novo conteudo")

        assertEquals("novo conteudo", arquivo.readText())
        assertFalse(java.io.File(arquivo.path + ".tmp").exists())
    }

    @Test
    fun `temporario deixado por uma gravacao interrompida nao vira o log`() = with(CrashReporter) {
        val arquivo = pasta.newFile("crash_log.txt").apply { writeText("log bom") }
        java.io.File(arquivo.path + ".tmp").writeText("meio escr")

        assertEquals("log bom", readLogFile(arquivo))

        writeAtomically(arquivo, "log novo")
        assertEquals("log novo", arquivo.readText())
        assertFalse(java.io.File(arquivo.path + ".tmp").exists())
    }
}
