package com.dealhunter.app.core.ui.util

import com.dealhunter.app.core.domain.model.AllTimeLow
import com.dealhunter.app.core.domain.model.Game
import com.dealhunter.app.core.domain.model.KeyshopPrice
import com.dealhunter.app.core.domain.model.Price
import com.dealhunter.app.core.domain.pricing.BestOffer
import com.dealhunter.app.core.domain.pricing.resolveBestOffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareUtilTest {
    private val baseGame = Game(
        id = "game-1",
        title = "Hades",
        coverUrl = null,
        steamAppId = 1145360,
    )

    private fun price(
        current: Double = 19.99,
        regular: Double = 99.90,
        cut: Int = 80,
        store: String = "Steam",
        url: String = "https://store.steampowered.com/app/1145360",
        currency: String = "BRL",
        flag: String? = null,
    ) = Price(
        current = current,
        regular = regular,
        cut = cut,
        storeName = store,
        storeId = "steam",
        url = url,
        currency = currency,
        flag = flag,
    )

    private fun offer(
        currentPrice: Double = 19.99,
        regularPrice: Double? = 99.90,
        currency: String = "BRL",
        storeName: String = "Steam",
        url: String = "https://store.steampowered.com/app/1145360",
        cut: Int = 80,
        isHistoricalLow: Boolean = false,
    ) = BestOffer(
        currentPrice = currentPrice,
        regularPrice = regularPrice,
        currency = currency,
        storeName = storeName,
        url = url,
        cut = cut,
        isHistoricalLow = isHistoricalLow,
    )

    // ── buildGameDealShareText ────────────────────────────────────────────────

    @Test
    fun `inclui linha de menor preco historico quando isHistoricalLow eh true`() {
        val text = ShareUtil.buildGameDealShareText(
            game = baseGame,
            offer = offer(isHistoricalLow = true),
        )

        assertTrue("deve mencionar Hades", text.contains("Hades"))
        assertTrue("deve mostrar -80%", text.contains("(-80%)"))
        assertTrue("deve incluir loja", text.contains("na Steam"))
        assertTrue("deve incluir linha De/Por", text.contains("De ") && text.contains(" por "))
        assertTrue("deve marcar ATL", text.contains("Menor preço histórico"))
        assertTrue("deve incluir URL", text.contains("https://store.steampowered.com/app/1145360"))
        assertTrue("deve assinar via GameHunter", text.endsWith("via GameHunter"))
    }

    @Test
    fun `desconto sem ATL nao mostra linha de ATL`() {
        val text = ShareUtil.buildGameDealShareText(
            game = baseGame.copy(title = "Cyberpunk 2077"),
            offer = offer(currentPrice = 89.99, regularPrice = 199.90, cut = 55, isHistoricalLow = false),
        )

        assertTrue(text.contains("Cyberpunk 2077"))
        assertTrue(text.contains("(-55%)"))
        assertTrue(text.contains("De ") && text.contains(" por "))
        assertFalse("nao deve marcar ATL", text.contains("Menor preço histórico"))
    }

    @Test
    fun `sem desconto usa variante neutra sem De Por nem ATL`() {
        val text = ShareUtil.buildGameDealShareText(
            game = baseGame.copy(title = "Hollow Knight"),
            offer = offer(currentPrice = 37.99, regularPrice = 37.99, cut = 0, isHistoricalLow = false),
        )

        assertTrue("usa traco em vez de por", text.contains("Hollow Knight* — "))
        assertFalse("nao tem percentual", text.contains("(-"))
        assertFalse("nao tem linha De/Por", text.contains("De ") && text.contains(" por "))
        assertFalse("nao marca ATL", text.contains("Menor preço histórico"))
    }

    @Test
    fun `moeda USD formata com cifrao em vez de R$`() {
        val text = ShareUtil.buildGameDealShareText(
            game = baseGame,
            offer = offer(currentPrice = 9.99, regularPrice = 24.99, cut = 60, currency = "USD"),
        )

        assertFalse("nao deve usar R$", text.contains("R$"))
        assertTrue("deve usar cifrao USD", text.contains("$9.99") || text.contains("$"))
    }

    // ── resolveBestOffer — casos keyshop ─────────────────────────────────────

    @Test
    fun `keyshop mais barato vence a loja oficial`() {
        val keyshop = KeyshopPrice(
            currentPrice = 9.99,
            historicalLow = 8.00,
            currency = "BRL",
            gameUrl = "https://gg.deals/game/hades/",
        )
        val result = resolveBestOffer(
            prices = listOf(price(current = 19.99, currency = "BRL")),
            keyshopPrice = keyshop,
            ignoreKeyshopFromBestPrice = false,
            allTimeLow = null,
        )!!

        assertEquals("Keyshop", result.storeName)
        assertEquals(9.99, result.currentPrice, 0.001)
        assertEquals("https://gg.deals/game/hades/", result.url)
    }

    @Test
    fun `texto compartilhado com keyshop cita Keyshop e usa url do keyshop`() {
        val keyshopOffer = offer(
            currentPrice = 9.99,
            regularPrice = 99.90,
            storeName = "Keyshop",
            url = "https://gg.deals/game/hades/",
            cut = 90,
            isHistoricalLow = false,
        )
        val text = ShareUtil.buildGameDealShareText(game = baseGame, offer = keyshopOffer)

        assertTrue("deve citar Keyshop", text.contains("na Keyshop"))
        assertTrue("deve usar url do keyshop", text.contains("https://gg.deals/game/hades/"))
        assertFalse("nao deve usar url Steam", text.contains("steampowered.com"))
    }

    @Test
    fun `ignoreKeyshopFromBestPrice true usa loja oficial mesmo sendo mais cara`() {
        val keyshop = KeyshopPrice(
            currentPrice = 9.99,
            historicalLow = null,
            currency = "BRL",
            gameUrl = "https://gg.deals/game/hades/",
        )
        val result = resolveBestOffer(
            prices = listOf(price(current = 19.99, currency = "BRL")),
            keyshopPrice = keyshop,
            ignoreKeyshopFromBestPrice = true,
            allTimeLow = null,
        )!!

        assertEquals("Steam", result.storeName)
        assertEquals(19.99, result.currentPrice, 0.001)
    }

    @Test
    fun `moeda incompativel entre keyshop e ITAD usa loja oficial`() {
        val keyshop = KeyshopPrice(
            currentPrice = 5.00,
            historicalLow = null,
            currency = "USD",
            gameUrl = "https://gg.deals/game/hades/",
        )
        val result = resolveBestOffer(
            prices = listOf(price(current = 19.99, currency = "BRL")),
            keyshopPrice = keyshop,
            ignoreKeyshopFromBestPrice = false,
            allTimeLow = null,
        )!!

        assertEquals("Steam", result.storeName)
    }

    @Test
    fun `keyshop com currentPrice menor ou igual a historicalLow marca isHistoricalLow`() {
        val keyshop = KeyshopPrice(
            currentPrice = 7.99,
            historicalLow = 8.00,
            currency = "BRL",
            gameUrl = "https://gg.deals/game/hades/",
        )
        val result = resolveBestOffer(
            prices = listOf(price(current = 19.99, currency = "BRL")),
            keyshopPrice = keyshop,
            ignoreKeyshopFromBestPrice = false,
            allTimeLow = null,
        )!!

        assertTrue("deve marcar como ATL", result.isHistoricalLow)
    }

    @Test
    fun `sem precos e sem keyshop retorna null`() {
        val result = resolveBestOffer(
            prices = emptyList(),
            keyshopPrice = null,
            ignoreKeyshopFromBestPrice = false,
            allTimeLow = null,
        )
        assertNull(result)
    }

    @Test
    fun `loja oficial com flag H marca isHistoricalLow`() {
        val result = resolveBestOffer(
            prices = listOf(price(flag = "H")),
            keyshopPrice = null,
            ignoreKeyshopFromBestPrice = false,
            allTimeLow = null,
        )!!

        assertTrue(result.isHistoricalLow)
    }

    @Test
    fun `loja oficial com preco igual ao allTimeLow marca isHistoricalLow`() {
        val atl = AllTimeLow(price = 19.99, date = 0L, storeName = "Steam", cut = 80)
        val result = resolveBestOffer(
            prices = listOf(price(current = 19.99, flag = null)),
            keyshopPrice = null,
            ignoreKeyshopFromBestPrice = false,
            allTimeLow = atl,
        )!!

        assertTrue(result.isHistoricalLow)
    }
}
