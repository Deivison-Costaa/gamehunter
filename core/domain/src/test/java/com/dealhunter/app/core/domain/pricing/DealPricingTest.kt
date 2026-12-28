package com.dealhunter.app.core.domain.pricing

import com.dealhunter.app.core.domain.model.Deal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class DealPricingTest {
    private fun oferta(
        preco: Double = 60.0,
        normal: Double = 100.0,
        savings: Int = 40,
        atl: Boolean = false,
        hot: Boolean = false,
    ) = Deal(
        id = "d",
        gameId = "g",
        title = "Jogo",
        coverUrl = null,
        salePrice = preco,
        normalPrice = normal,
        savings = savings,
        storeName = "Steam",
        storeId = "steam",
        dealUrl = "",
        isAllTimeLow = atl,
        isHotDeal = hot,
    )

    @Test
    fun `keyshop mais barato substitui preco loja e desconto e zera os selos`() {
        val r = oferta(atl = true, hot = true).withKeyshopOffer(49.99)

        assertEquals(49.99, r.salePrice, 0.0)
        assertEquals("Keyshop", r.storeName)
        assertEquals(50, r.savings)
        assertFalse(r.isAllTimeLow)
        assertFalse(r.isHotDeal)
    }

    @Test
    fun `keyshop igual ou mais caro nao muda a oferta`() {
        val base = oferta()

        assertSame(base, base.withKeyshopOffer(60.0))
        assertSame(base, base.withKeyshopOffer(70.0))
    }

    @Test
    fun `sem preco normal mantem o desconto da oferta`() {
        assertEquals(40, oferta(normal = 0.0).withKeyshopOffer(30.0).savings)
    }

    @Test
    fun `abaixo do minimo historico vira HOT e igual vira ATL`() {
        assertTrue(oferta(preco = 40.0).withHistoryLow(50.0).isHotDeal)
        assertTrue(oferta(preco = 50.0).withHistoryLow(50.0).isAllTimeLow)
        val acima = oferta(preco = 50.01)
        assertSame(acima, acima.withHistoryLow(50.0))
    }

    @Test
    fun `oferta que ja tem selo nao e reavaliada`() {
        val atl = oferta(preco = 10.0, atl = true)
        val hot = oferta(preco = 10.0, hot = true)

        assertSame(atl, atl.withHistoryLow(50.0))
        assertSame(hot, hot.withHistoryLow(50.0))
    }

    @Test
    fun `selos por flag da ITAD`() {
        assertEquals(DealBadges(isHot = true, isAtl = false), dealBadges(50.0, null, listOf("N")))
        assertEquals(DealBadges(isHot = false, isAtl = true), dealBadges(50.0, null, listOf("H", null)))
        assertEquals(DealBadges(false, false), dealBadges(50.0, null, listOf("S")))
    }

    @Test
    fun `selos por comparacao com o minimo e HOT tem prioridade sobre ATL`() {
        assertEquals(DealBadges(isHot = true, isAtl = false), dealBadges(40.0, 50.0))
        assertEquals(DealBadges(isHot = false, isAtl = true), dealBadges(50.0, 50.0))
        assertEquals(DealBadges(false, false), dealBadges(60.0, 50.0))
        assertEquals(DealBadges(isHot = true, isAtl = false), dealBadges(50.0, 50.0, listOf("N", "H")))
        assertEquals(DealBadges(false, false), dealBadges(null, 50.0))
    }

    @Test
    fun `gratis exige preco zero e desconto de 100 por cento`() {
        assertTrue(isFreeOffer(0.0, 100))
        assertFalse("preço ausente (0,0 por padrão do DTO) não é jogo grátis", isFreeOffer(0.0, 0))
        assertFalse(isFreeOffer(0.0, 50))
        assertFalse(isFreeOffer(9.99, 100))
    }
}
