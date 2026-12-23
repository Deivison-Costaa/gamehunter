package com.dealhunter.app.core.network.mapper

import com.dealhunter.app.core.network.dto.itad.ItadAmountDto
import com.dealhunter.app.core.network.dto.itad.ItadDealItemDto
import com.dealhunter.app.core.network.dto.itad.ItadShopRefDto
import com.dealhunter.app.core.network.mapper.ItadMapper.toPrice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ItadMapperTest {
    private fun item(
        voucher: String? = null,
        flag: String? = null,
    ) = ItadDealItemDto(
        shop = ItadShopRefDto(id = 61, name = "Steam"),
        price = ItadAmountDto(amount = 40.0, currency = "BRL"),
        regular = ItadAmountDto(amount = 100.0, currency = "BRL"),
        cut = 60,
        voucher = voucher,
        flag = flag,
        url = "https://loja.test/x",
    )

    @Test
    fun `mapeia preco regular corte loja moeda e flag`() {
        val p = item(flag = "H").toPrice()

        assertEquals(40.0, p.current, 0.0)
        assertEquals(100.0, p.regular, 0.0)
        assertEquals(60, p.cut)
        assertEquals("Steam", p.storeName)
        assertEquals("61", p.storeId)
        assertEquals("BRL", p.currency)
        assertEquals("H", p.flag)
    }

    @Test
    fun `voucher em branco vira nulo e o valor real e mantido`() {
        assertNull(item(voucher = "  ").toPrice().voucher)
        assertEquals("CUPOM10", item(voucher = "CUPOM10").toPrice().voucher)
    }

    @Test
    fun `carrega o menor preco da loja quando informado`() {
        val p = item().toPrice(storeLow = 25.0, storeLowCut = 75)

        assertEquals(25.0, p.storeLow!!, 0.0)
        assertEquals(75, p.storeLowCut)
    }
}
