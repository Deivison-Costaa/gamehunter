package com.dealhunter.app.core.data.util

import com.dealhunter.app.core.domain.model.PriceHistory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StoreFilterUtilTest {
    private fun history(
        storeName: String,
        price: Double = 10.0,
    ): PriceHistory = PriceHistory(price = price, date = 0L, storeId = "0", storeName = storeName)

    @Test
    fun `RDR2 com Rockstar e Epic desativados remove keyshop sem DRM do historico`() {
        // Cenário real: GreenManGaming revende RDR2 (publisher Rockstar) e o datapoint de
        // histórico da ITAD não traz DRM. Sem inferência por publisher, vazava no "Mínimo histórico".
        val data = listOf(
            history("Steam"),
            history("GreenManGaming", price = 5.0),
            history("GamersGate", price = 6.0),
        )
        val result = applyPublisherInferenceToHistory(
            history = data,
            publisher = "Rockstar Games",
            disabledStores = setOf(ExcludedStoreKeys.ROCKSTAR, ExcludedStoreKeys.EPIC),
        )
        assertEquals(listOf("Steam"), result.map { it.storeName })
    }

    @Test
    fun `lojas canonicas sem DRM sao mantidas pela inferencia`() {
        // Steam e lojas mapeadas têm DRM implícito pela plataforma — não devem ser inferidas.
        val data = listOf(history("Steam"), history("GOG"))
        val result = applyPublisherInferenceToHistory(
            history = data,
            publisher = "Rockstar Games",
            disabledStores = setOf(ExcludedStoreKeys.ROCKSTAR),
        )
        assertEquals(listOf("Steam", "GOG"), result.map { it.storeName })
    }

    @Test
    fun `disabledStores vazio retorna historico intacto`() {
        val data = listOf(history("GreenManGaming"))
        val result = applyPublisherInferenceToHistory(
            history = data,
            publisher = "Rockstar Games",
            disabledStores = emptySet(),
        )
        assertEquals(data, result)
    }

    @Test
    fun `publisher sem launcher proprietario nao filtra keyshops`() {
        val data = listOf(history("GreenManGaming"))
        val result = applyPublisherInferenceToHistory(
            history = data,
            publisher = "Devolver Digital",
            disabledStores = setOf(ExcludedStoreKeys.ROCKSTAR),
        )
        assertEquals(data, result)
    }

    @Test
    fun `keyshop sobrevive quando o launcher inferido nao esta desativado`() {
        // RDR2 keyshop com apenas Epic desativado: o DRM inferido é Rockstar, que continua ativo.
        val data = listOf(history("GreenManGaming"))
        val result = applyPublisherInferenceToHistory(
            history = data,
            publisher = "Rockstar Games",
            disabledStores = setOf(ExcludedStoreKeys.EPIC),
        )
        assertEquals(listOf("GreenManGaming"), result.map { it.storeName })
    }

    @Test
    fun `isStoreNameAllowed nao bloqueia keyshop por nome - garante necessidade da inferencia`() {
        // Documenta a lacuna que a inferência cobre: o filtro por nome sozinho deixa GMG passar.
        assertTrue(isStoreNameAllowed("GreenManGaming", setOf(ExcludedStoreKeys.ROCKSTAR)))
        assertFalse(isStoreNameAllowed("Rockstar", setOf(ExcludedStoreKeys.ROCKSTAR)))
    }
}
