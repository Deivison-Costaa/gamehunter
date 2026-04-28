package com.dealhunter.app.core.ui.util

import com.dealhunter.app.core.domain.model.AllTimeLow
import com.dealhunter.app.core.domain.model.Game
import com.dealhunter.app.core.domain.model.Price
import org.junit.Assert.assertFalse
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

    @Test
    fun `inclui linha de menor preco historico quando flag eh H`() {
        val text = ShareUtil.buildGameDealShareText(
            game = baseGame,
            bestPrice = price(flag = "H"),
            allTimeLow = null,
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
    fun `desconto sem flag historico nao mostra linha de ATL`() {
        val text = ShareUtil.buildGameDealShareText(
            game = baseGame.copy(title = "Cyberpunk 2077"),
            bestPrice = price(current = 89.99, regular = 199.90, cut = 55, flag = null),
            allTimeLow = AllTimeLow(price = 49.90, date = 0L, storeName = "Steam", cut = 75),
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
            bestPrice = price(current = 37.99, regular = 37.99, cut = 0, flag = null),
            allTimeLow = null,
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
            bestPrice = price(current = 9.99, regular = 24.99, cut = 60, currency = "USD"),
            allTimeLow = null,
        )

        assertFalse("nao deve usar R$", text.contains("R$"))
        assertTrue("deve usar cifrao USD", text.contains("$9.99") || text.contains("$"))
    }
}
