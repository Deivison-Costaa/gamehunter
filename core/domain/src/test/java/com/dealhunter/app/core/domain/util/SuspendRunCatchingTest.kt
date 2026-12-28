package com.dealhunter.app.core.domain.util

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class SuspendRunCatchingTest {
    @Test
    fun `sucesso vira Result success`() {
        assertEquals(42, suspendRunCatching { 42 }.getOrNull())
    }

    @Test
    fun `erro comum vira Result failure com a mesma excecao`() {
        val erro = IOException("sem rede")

        val resultado = suspendRunCatching { throw erro }

        assertSame(erro, resultado.exceptionOrNull())
    }

    @Test(expected = CancellationException::class)
    fun `CancellationException e relancada`() {
        suspendRunCatching { throw CancellationException("cancelado") }
    }

    @Test
    fun `cancelar a corrotina interrompe o trabalho em vez de ser engolido`() = runTest {
        val chegouAoFim = CompletableDeferred<Boolean>()
        val trabalho =
            async {
                suspendRunCatching { delay(10_000) }
                chegouAoFim.complete(true)
            }

        trabalho.cancel()
        trabalho.join()

        assertTrue("o código depois do suspendRunCatching não deve rodar", !chegouAoFim.isCompleted)
    }
}
