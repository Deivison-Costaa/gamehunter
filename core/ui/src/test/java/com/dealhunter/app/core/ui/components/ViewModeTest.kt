package com.dealhunter.app.core.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class ViewModeTest {
    @Test
    fun `nomes validos viram o modo correspondente`() {
        assertEquals(ViewMode.GRID, ViewMode.fromName("GRID"))
        assertEquals(ViewMode.LIST, ViewMode.fromName("LIST"))
    }

    @Test
    fun `valor ausente ou desconhecido volta para GRID em vez de lancar excecao`() {
        assertEquals(ViewMode.GRID, ViewMode.fromName(null))
        assertEquals(ViewMode.GRID, ViewMode.fromName(""))
        assertEquals(ViewMode.GRID, ViewMode.fromName("list"))
        assertEquals(ViewMode.GRID, ViewMode.fromName("COMPACT"))
    }
}
