package com.dealhunter.app.core.data.repository

import com.dealhunter.app.core.data.database.dao.KeyshopUpdate
import com.dealhunter.app.core.data.database.dao.SavedGameDao
import com.dealhunter.app.core.domain.model.Price
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class MyListRepositoryImplTest {
    private val dao = mockk<SavedGameDao>(relaxed = true)
    private val clock: Clock = Clock.fixed(Instant.parse("2026-05-01T10:00:00Z"), ZoneOffset.UTC)
    private val repo = MyListRepositoryImpl(dao, clock)

    private fun preco(valor: Double) = Price(
        current = valor,
        regular = 100.0,
        cut = 10,
        storeName = "Steam",
        storeId = "61",
        url = "u",
    )

    @Test
    fun `precos de varios jogos vao numa unica transacao`() = runTest {
        val lote = slot<List<com.dealhunter.app.core.data.database.dao.PriceUpdate>>()
        coEvery { dao.updatePricesBatch(capture(lote)) } returns Unit

        repo.savePriceSnapshots(mapOf("a" to listOf(preco(10.0)), "b" to listOf(preco(20.0))))

        coVerify(exactly = 1) { dao.updatePricesBatch(any()) }
        coVerify(exactly = 0) { dao.updatePrices(any(), any(), any()) }
        assertEquals(setOf("a", "b"), lote.captured.map { it.gameId }.toSet())
        assertEquals(clock.millis(), lote.captured.first().updatedAt)
    }

    @Test
    fun `lote vazio nao abre transacao`() = runTest {
        repo.savePriceSnapshots(emptyMap())
        repo.saveAllTimeLows(emptyMap())
        repo.updateKeyshopPrices(emptyMap())

        coVerify(exactly = 0) { dao.updatePricesBatch(any()) }
        coVerify(exactly = 0) { dao.updateAllTimeLowBatch(any()) }
        coVerify(exactly = 0) { dao.updateKeyshopBatch(any()) }
    }

    @Test
    fun `keyshop em lote grava preco e moeda e limpa com nulo`() = runTest {
        val lote = slot<List<KeyshopUpdate>>()
        coEvery { dao.updateKeyshopBatch(capture(lote)) } returns Unit

        repo.updateKeyshopPrices(mapOf("a" to (9.9 to "BRL"), "b" to null))

        val porJogo = lote.captured.associateBy { it.gameId }
        assertEquals(9.9, porJogo.getValue("a").price!!, 0.0)
        assertEquals("BRL", porJogo.getValue("a").currency)
        assertEquals(null, porJogo.getValue("b").price)
    }

    @Test
    fun `menor preco historico em lote com nulo grava json nulo`() = runTest {
        val lote = slot<List<com.dealhunter.app.core.data.database.dao.AllTimeLowUpdate>>()
        coEvery { dao.updateAllTimeLowBatch(capture(lote)) } returns Unit

        repo.saveAllTimeLows(mapOf("a" to null))

        assertEquals(null, lote.captured.single().atlJson)
    }
}
