package com.dealhunter.app.core.data.diagnostics

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CrashReporterTest {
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
}
