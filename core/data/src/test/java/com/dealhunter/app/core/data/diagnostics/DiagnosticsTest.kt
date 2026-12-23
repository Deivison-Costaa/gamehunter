package com.dealhunter.app.core.data.diagnostics

import android.app.ApplicationExitInfo
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

class DiagnosticsTest {
    @Test
    fun `diagnostico sem crash e sem avisos e vazio`() = with(CrashReporter) {
        assertNull(composeDiagnostics(null, emptyList()))
        assertNull(composeDiagnostics("  ", emptyList()))
    }

    @Test
    fun `diagnostico junta o crash e os avisos recentes`() = with(CrashReporter) {
        val texto = composeDiagnostics("CRASH AQUI\n", listOf("linha 1", "linha 2"))

        assertNotNull(texto)
        assertTrue(texto!!.startsWith("CRASH AQUI"))
        assertTrue(texto.contains("Avisos e erros recentes"))
        assertTrue(texto.endsWith("linha 1\nlinha 2"))
    }

    @Test
    fun `so avisos tambem geram diagnostico`() = with(CrashReporter) {
        assertTrue(composeDiagnostics(null, listOf("x"))!!.contains("x"))
    }

    @Test
    fun `so motivos de falha viram entrada no log`() {
        assertNotNull(ExitReasonRecorder.labelFor(ApplicationExitInfo.REASON_ANR))
        assertNotNull(ExitReasonRecorder.labelFor(ApplicationExitInfo.REASON_CRASH_NATIVE))
        assertNull(ExitReasonRecorder.labelFor(ApplicationExitInfo.REASON_USER_REQUESTED))
        assertNull(ExitReasonRecorder.labelFor(ApplicationExitInfo.REASON_EXIT_SELF))
        assertNull(ExitReasonRecorder.labelFor(ApplicationExitInfo.REASON_LOW_MEMORY))
    }

    @Test
    fun `entrada de saida anterior tem horario com fuso e descricao sem segredo`() {
        val entrada =
            ExitReasonRecorder.formatEntry(
                "ANR (app não respondeu)",
                1_766_486_400_000L,
                "Input dispatching timed out key=ABC123SEGREDO",
                ZoneOffset.ofHours(-3),
            )

        assertTrue(entrada, entrada.contains("timestamp: 2025-12-23T07:40:00-03:00"))
        assertTrue(entrada.contains("ANR (app não respondeu)"))
        assertTrue(entrada, !entrada.contains("ABC123SEGREDO"))
    }
}
