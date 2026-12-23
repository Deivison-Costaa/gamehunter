package com.dealhunter.app.core.domain.usecase

import com.dealhunter.app.core.domain.model.AlertType
import com.dealhunter.app.core.domain.model.KEYSHOP_STORE_ID
import com.dealhunter.app.core.domain.model.Price
import com.dealhunter.app.core.domain.model.PriceAlert
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class CheckPriceAlertsUseCaseTest {
    private val useCase = CheckPriceAlertsUseCase()

    private fun price(
        current: Double,
        cut: Int,
        storeId: String = "61",
    ) = Price(current = current, regular = 100.0, cut = cut, storeName = "Loja $storeId", storeId = storeId, url = "")

    private fun alert(
        tipo: AlertType,
        limite: Double,
        lojas: List<Int> = emptyList(),
        ativo: Boolean = true,
    ) = PriceAlert(
        gameId = "g",
        alertType = tipo,
        threshold = limite,
        storeIds = lojas,
        isEnabled = ativo,
        createdAt = Instant.EPOCH,
    )

    @Test
    fun `percentual dispara quando o desconto atinge o minimo`() {
        val resultado = useCase(listOf(price(50.0, cut = 50), price(80.0, cut = 20)), alert(AlertType.PERCENTAGE, 40.0))

        assertEquals(listOf(50.0), resultado.map { it.current })
    }

    @Test
    fun `preco maximo dispara quando o preco esta no limite ou abaixo`() {
        val resultado = useCase(listOf(price(30.0, 70), price(30.01, 70), price(10.0, 90)), alert(AlertType.MAX_PRICE, 30.0))

        assertEquals(listOf(30.0, 10.0), resultado.map { it.current })
    }

    @Test
    fun `alerta desativado nunca dispara`() {
        assertTrue(useCase(listOf(price(1.0, 99)), alert(AlertType.PERCENTAGE, 10.0, ativo = false)).isEmpty())
    }

    @Test
    fun `filtro de lojas considera so as lojas escolhidas e keyshop pelo id sentinela`() {
        val precos = listOf(price(10.0, 90, "61"), price(10.0, 90, "35"), price(10.0, 90, "keyshop"))

        val soSteam = useCase(precos, alert(AlertType.PERCENTAGE, 50.0, lojas = listOf(61)))
        val steamEKeyshop = useCase(precos, alert(AlertType.PERCENTAGE, 50.0, lojas = listOf(61, KEYSHOP_STORE_ID)))

        assertEquals(listOf("61"), soSteam.map { it.storeId })
        assertEquals(listOf("61", "keyshop"), steamEKeyshop.map { it.storeId })
    }

    @Test
    fun `percentual com limite zero nunca dispara mesmo sem desconto`() {
        val resultado = useCase(listOf(price(100.0, cut = 0)), alert(AlertType.PERCENTAGE, 0.0))

        assertTrue("limite 0 gravado por versões antigas não pode virar alerta de tudo", resultado.isEmpty())
    }

    @Test
    fun `preco maximo dispara com jogo gratis de verdade com 100 por cento de desconto`() {
        val resultado = useCase(listOf(price(0.0, cut = 100)), alert(AlertType.MAX_PRICE, 30.0))

        assertEquals(listOf(0.0), resultado.map { it.current })
    }

    @Test
    fun `preco zero sem desconto de 100 por cento e dado ausente e nao dispara`() {
        val resultado = useCase(listOf(price(0.0, cut = 0)), alert(AlertType.MAX_PRICE, 30.0))

        assertTrue(resultado.isEmpty())
    }
}
