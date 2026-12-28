package com.dealhunter.app.core.domain.pricing

import com.dealhunter.app.core.domain.model.AllTimeLow
import com.dealhunter.app.core.domain.model.KeyshopPrice
import com.dealhunter.app.core.domain.model.Price
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * "Golden master" da melhor oferta: fixa o comportamento atual antes de a regra ir para o domínio
 * (revisão geral, passo 5.1). Qualquer diferença depois deve estar declarada no `execucao.md`.
 */
class BestOfferResolverTest {
    private fun preco(
        atual: Double,
        regular: Double = 100.0,
        cut: Int = 0,
        loja: String = "Steam",
        moeda: String = "BRL",
        flag: String? = null,
    ) = Price(
        current = atual,
        regular = regular,
        cut = cut,
        storeName = loja,
        storeId = loja.lowercase(),
        url = "https://loja.test/$loja",
        currency = moeda,
        flag = flag,
    )

    private fun keyshop(
        atual: Double,
        minimo: Double? = null,
        moeda: String = "BRL",
    ) = KeyshopPrice(currentPrice = atual, historicalLow = minimo, currency = moeda, gameUrl = "https://gg.deals/x")

    @Test
    fun `sem precos e sem keyshop nao ha oferta`() {
        assertNull(resolveBestOffer(emptyList(), null, false, null))
    }

    @Test
    fun `jogo sem desconto devolve o menor preco sem selo`() {
        val oferta = checkNotNull(resolveBestOffer(listOf(preco(100.0), preco(120.0, loja = "GOG")), null, false, null))

        assertEquals(100.0, oferta.currentPrice, 0.0)
        assertEquals("Steam", oferta.storeName)
        assertEquals(0, oferta.cut)
        assertFalse(oferta.isHistoricalLow)
    }

    @Test
    fun `com desconto usa o corte informado pela loja`() {
        val oferta = checkNotNull(resolveBestOffer(listOf(preco(60.0, cut = 40), preco(80.0, cut = 20, loja = "GOG")), null, false, null))

        assertEquals(60.0, oferta.currentPrice, 0.0)
        assertEquals(40, oferta.cut)
        assertFalse(oferta.isHistoricalLow)
    }

    @Test
    fun `flags H e N da ITAD marcam menor preco historico`() {
        assertTrue(checkNotNull(resolveBestOffer(listOf(preco(50.0, flag = "H")), null, false, null)).isHistoricalLow)
        assertTrue(checkNotNull(resolveBestOffer(listOf(preco(50.0, flag = "N")), null, false, null)).isHistoricalLow)
    }

    @Test
    fun `no minimo historico ou abaixo dele marca historical low`() {
        val minimo = AllTimeLow(price = 50.0, date = 0L, storeName = "Steam", cut = 50)

        assertTrue(checkNotNull(resolveBestOffer(listOf(preco(50.0)), null, false, minimo)).isHistoricalLow)
        assertTrue(checkNotNull(resolveBestOffer(listOf(preco(40.0)), null, false, minimo)).isHistoricalLow)
        assertFalse(checkNotNull(resolveBestOffer(listOf(preco(50.01)), null, false, minimo)).isHistoricalLow)
    }

    @Test
    fun `jogo gratis devolve preco zero`() {
        val oferta = checkNotNull(resolveBestOffer(listOf(preco(0.0, regular = 50.0, cut = 100)), null, false, null))

        assertEquals(0.0, oferta.currentPrice, 0.0)
        assertEquals(100, oferta.cut)
    }

    @Test
    fun `keyshop em BRL mais barato vence a loja oficial`() {
        val oficial = preco(80.0, regular = 100.0, cut = 20)
        val oferta = checkNotNull(resolveBestOffer(listOf(oficial), keyshop(60.0, minimo = 60.0), false, null))

        assertEquals("Keyshop", oferta.storeName)
        assertEquals(60.0, oferta.currentPrice, 0.0)
        assertEquals(40, oferta.cut)
        assertTrue("no mínimo do próprio keyshop", oferta.isHistoricalLow)
    }

    @Test
    fun `keyshop mais caro ou igual nao vence`() {
        assertEquals("Steam", checkNotNull(resolveBestOffer(listOf(preco(60.0)), keyshop(60.0), false, null)).storeName)
        assertEquals("Steam", checkNotNull(resolveBestOffer(listOf(preco(60.0)), keyshop(70.0), false, null)).storeName)
    }

    @Test
    fun `keyshop em dolar nao vence uma loja em reais`() {
        val oferta = checkNotNull(resolveBestOffer(listOf(preco(80.0)), keyshop(10.0, moeda = "USD"), false, null))

        assertEquals("Steam", oferta.storeName)
    }

    @Test
    fun `keyshop ignorado pelo usuario nao vence`() {
        val oferta = checkNotNull(resolveBestOffer(listOf(preco(80.0)), keyshop(10.0), true, null))

        assertEquals("Steam", oferta.storeName)
    }

    @Test
    fun `so keyshop sem lojas oficiais ainda gera oferta`() {
        val oferta = resolveBestOffer(emptyList(), keyshop(30.0), false, null)

        assertNotNull(oferta)
        assertEquals("Keyshop", oferta!!.storeName)
        assertEquals(0, oferta.cut)
    }
}
