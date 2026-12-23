package com.dealhunter.app.core.notifications

import com.dealhunter.app.core.data.database.dao.AlertLogDao
import com.dealhunter.app.core.data.database.dao.AllTimeLowUpdate
import com.dealhunter.app.core.data.database.dao.GameDao
import com.dealhunter.app.core.data.database.dao.PriceUpdate
import com.dealhunter.app.core.data.database.dao.SavedGameDao
import com.dealhunter.app.core.data.database.entity.AlertLogEntity
import com.dealhunter.app.core.data.database.entity.SavedGameEntity
import com.dealhunter.app.core.data.datastore.NotificationConfigDataStore
import com.dealhunter.app.core.data.datastore.NotificationSchedule
import com.dealhunter.app.core.data.datastore.UserPreferencesDataStore
import com.dealhunter.app.core.domain.model.AlertType
import com.dealhunter.app.core.domain.model.KeyshopPrice
import com.dealhunter.app.core.domain.model.PriceAlert
import com.dealhunter.app.core.domain.repository.GameRepository
import com.dealhunter.app.core.domain.repository.PriceAlertRepository
import com.dealhunter.app.core.domain.usecase.CheckPriceAlertsUseCase
import com.dealhunter.app.core.network.dto.itad.ItadAmountDto
import com.dealhunter.app.core.network.dto.itad.ItadDealItemDto
import com.dealhunter.app.core.network.dto.itad.ItadHistoryLowDto
import com.dealhunter.app.core.network.dto.itad.ItadHistoryLowItemDto
import com.dealhunter.app.core.network.dto.itad.ItadPriceDto
import com.dealhunter.app.core.network.dto.itad.ItadShopRefDto
import com.dealhunter.app.core.network.service.ItadApiService
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/** Caracterização da verificação de alertas: o que a regra faz hoje, com DAOs e ITAD falsos. */
class PriceAlertRunnerTest {
    private val savedGameDao = mockk<SavedGameDao>(relaxed = true)
    private val gameDao = mockk<GameDao>(relaxed = true)
    private val alertRepo = mockk<PriceAlertRepository>()
    private val itad = mockk<ItadApiService>()
    private val alertLogDao = mockk<AlertLogDao>(relaxed = true)
    private val prefs = mockk<UserPreferencesDataStore>()
    private val gameRepository = mockk<GameRepository>()
    private val notificationConfig = mockk<NotificationConfigDataStore>()
    private val enviadas = mutableListOf<List<MatchingDeal>>()
    private val eventos = mutableListOf<String>()
    private var notificacoesAtivas = true
    private var falhaAoNotificar: Exception? = null
    private val notifier =
        object : AlertNotifier {
            override fun areNotificationsEnabled() = notificacoesAtivas

            override fun notifyDeals(matches: List<MatchingDeal>) {
                eventos += "notificar"
                falhaAoNotificar?.let { throw it }
                enviadas += matches
            }
        }
    private val clock: Clock = Clock.fixed(Instant.parse("2026-05-01T10:00:00Z"), ZoneOffset.UTC)

    private fun runner() = PriceAlertRunner(
        savedGameDao = savedGameDao,
        gameDao = gameDao,
        priceAlertRepository = alertRepo,
        itadApiService = itad,
        alertLogDao = alertLogDao,
        checkPriceAlertsUseCase = CheckPriceAlertsUseCase(),
        notifier = notifier,
        userPreferences = prefs,
        gameRepository = gameRepository,
        notificationConfig = notificationConfig,
        clock = clock,
    )

    private fun jogo(
        id: String,
        keyshop: Double? = null,
        keyshopHa: Long? = 60 * 60 * 1000L,
    ) = SavedGameEntity(
        id = id,
        gameId = id,
        title = "Jogo $id",
        coverUrl = null,
        savedAt = 0L,
        keyshopPrice = keyshop,
        keyshopCurrency = "BRL",
        keyshopUpdatedAt = keyshopHa?.let { clock.millis() - it } ?: 0L,
    )

    private val hoje09h = Instant.parse("2026-05-01T09:05:00Z").toEpochMilli()

    private fun registro(
        gameId: String,
        preco: Double,
        sentAt: Long,
    ) = AlertLogEntity(gameId = gameId, gameName = "Jogo $gameId", currentPrice = preco, sentAt = sentAt)

    private fun oferta(
        preco: Double,
        loja: String = "Steam",
        lojaId: Int = 61,
        moeda: String = "BRL",
        corte: Int = 50,
    ) = ItadDealItemDto(
        shop = ItadShopRefDto(lojaId, loja),
        price = ItadAmountDto(amount = preco, currency = moeda),
        regular = ItadAmountDto(amount = 100.0, currency = moeda),
        cut = corte,
        url = "https://loja/$loja",
    )

    private fun alerta(
        tipo: AlertType,
        limite: Double,
        lojas: List<Int> = emptyList(),
    ) = PriceAlert("", tipo, limite, lojas, true, Instant.EPOCH)

    private fun preparar(
        jogos: List<SavedGameEntity>,
        alertaGlobal: PriceAlert? = null,
        alertasPorJogo: List<PriceAlert> = emptyList(),
        recentes: List<AlertLogEntity> = emptyList(),
        lojasDesativadas: Set<String> = emptySet(),
        keyshopLigado: Boolean = true,
    ) {
        coEvery { savedGameDao.getAllOnce() } returns jogos
        every { alertRepo.getGlobalAlert() } returns flowOf(alertaGlobal)
        coEvery { alertRepo.getAllGameAlertsOnce() } returns alertasPorJogo
        coEvery { alertLogDao.getRecent(any()) } returns recentes
        every { prefs.getDisabledStores() } returns flowOf(lojasDesativadas)
        every { prefs.getKeyshopEnabled() } returns flowOf(keyshopLigado)
        coEvery { itad.getHistoryLow(any(), any()) } returns emptyList()
        coEvery { gameRepository.getKeyshopPricesBatch(any()) } returns emptyMap()
        every { notificationConfig.getSchedule() } returns flowOf(NotificationSchedule(hour = 9, minute = 0))
        coEvery { alertLogDao.insertAll(any()) } coAnswers {
            eventos += "gravar"
            firstArg<List<AlertLogEntity>>().indices.map { it + 1L }
        }
    }

    private fun precos(
        id: String,
        vararg itens: ItadDealItemDto,
    ) = ItadPriceDto(id = id, deals = itens.toList())

    @Test
    fun `sem jogos salvos nao consulta a ITAD nem notifica`() = runTest {
        preparar(jogos = emptyList())

        runner().run(bypassDedup = false)

        coVerify(exactly = 0) { itad.getPrices(any(), any(), any(), any(), any()) }
        assertTrue(enviadas.isEmpty())
    }

    @Test
    fun `alerta de preco maximo atingido notifica e grava o log de envio`() = runTest {
        preparar(listOf(jogo("a")), alertaGlobal = alerta(AlertType.MAX_PRICE, 50.0))
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns listOf(precos("a", oferta(40.0), oferta(70.0, "GOG", 35)))

        runner().run(bypassDedup = false)

        val envio = enviadas.single().single()
        assertEquals("a", envio.gameId)
        assertEquals(40.0, envio.price, 0.001)
        assertEquals("Steam", envio.storeName)
        val logs = slot<List<AlertLogEntity>>()
        coVerify { alertLogDao.insertAll(capture(logs)) }
        assertEquals("a", logs.captured.single().gameId)
        assertEquals(40.0, logs.captured.single().currentPrice, 0.001)
    }

    @Test
    fun `preco acima do limite nao notifica mas atualiza o cache de precos`() = runTest {
        preparar(listOf(jogo("a")), alertaGlobal = alerta(AlertType.MAX_PRICE, 30.0))
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns listOf(precos("a", oferta(40.0)))

        runner().run(bypassDedup = false)

        assertTrue(enviadas.isEmpty())
        val updates = slot<List<PriceUpdate>>()
        coVerify { savedGameDao.updatePricesBatch(capture(updates)) }
        assertEquals("a", updates.captured.single().gameId)
        assertTrue(
            updates.captured
                .single()
                .pricesJson
                .contains("Steam"),
        )
    }

    @Test
    fun `jogo notificado nas ultimas 22h nao notifica de novo`() = runTest {
        val recente = registro("a", 40.0, hoje09h)
        preparar(listOf(jogo("a")), alertaGlobal = alerta(AlertType.MAX_PRICE, 50.0), recentes = listOf(recente))
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns listOf(precos("a", oferta(40.0)))

        runner().run(bypassDedup = false)

        assertTrue(enviadas.isEmpty())
        coVerify { savedGameDao.updatePricesBatch(any()) }
    }

    @Test
    fun `bypassDedup notifica mesmo com envio recente e nao grava o log`() = runTest {
        val recente = registro("a", 40.0, hoje09h)
        preparar(listOf(jogo("a")), alertaGlobal = alerta(AlertType.MAX_PRICE, 50.0), recentes = listOf(recente))
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns listOf(precos("a", oferta(40.0)))

        runner().run(bypassDedup = true)

        assertEquals(1, enviadas.size)
        coVerify(exactly = 0) { alertLogDao.insertAll(any()) }
    }

    @Test
    fun `alerta por jogo tem prioridade sobre o global`() = runTest {
        val doJogo = PriceAlert("a", AlertType.MAX_PRICE, 10.0, emptyList(), true, Instant.EPOCH)
        preparar(listOf(jogo("a")), alertaGlobal = alerta(AlertType.MAX_PRICE, 50.0), alertasPorJogo = listOf(doJogo))
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns listOf(precos("a", oferta(40.0)))

        runner().run(bypassDedup = false)

        assertTrue("limite do jogo (10) vale mais que o global (50)", enviadas.isEmpty())
    }

    @Test
    fun `jogo sem alerta so tem o cache de precos atualizado`() = runTest {
        preparar(listOf(jogo("a")))
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns listOf(precos("a", oferta(40.0)))

        runner().run(bypassDedup = false)

        assertTrue(enviadas.isEmpty())
        coVerify(exactly = 0) { itad.getPrices(any(), deals = true, any(), any(), any()) }
        coVerify { savedGameDao.updatePricesBatch(any()) }
    }

    @Test
    fun `falha de rede num lote nao derruba a execucao`() = runTest {
        preparar(listOf(jogo("a")), alertaGlobal = alerta(AlertType.MAX_PRICE, 50.0))
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } throws IOException("sem rede")

        runner().run(bypassDedup = false)

        assertTrue(enviadas.isEmpty())
    }

    @Test
    fun `keyshop mais barato dispara o alerta quando a moeda e a mesma`() = runTest {
        preparar(listOf(jogo("a", keyshop = 40.0)), alertaGlobal = alerta(AlertType.MAX_PRICE, 50.0))
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns listOf(precos("a", oferta(60.0)))

        runner().run(bypassDedup = false)

        assertEquals("Keyshop", enviadas.single().single().storeName)
    }

    @Test
    fun `keyshop desligado nas preferencias e ignorado`() = runTest {
        preparar(listOf(jogo("a", keyshop = 40.0)), alertaGlobal = alerta(AlertType.MAX_PRICE, 50.0), keyshopLigado = false)
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns listOf(precos("a", oferta(60.0)))

        runner().run(bypassDedup = false)

        assertTrue(enviadas.isEmpty())
    }

    @Test
    fun `preco em dolar nao entra no alerta nem no cache`() = runTest {
        preparar(listOf(jogo("a")), alertaGlobal = alerta(AlertType.MAX_PRICE, 50.0))
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns listOf(precos("a", oferta(5.0, "Humble", 1, "USD")))

        runner().run(bypassDedup = false)

        assertTrue(enviadas.isEmpty())
        coVerify(exactly = 0) { savedGameDao.updatePricesBatch(any()) }
    }

    @Test
    fun `loja desativada nao dispara alerta`() = runTest {
        preparar(listOf(jogo("a")), alertaGlobal = alerta(AlertType.MAX_PRICE, 50.0), lojasDesativadas = setOf("epic"))
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns listOf(precos("a", oferta(20.0, "Epic Games Store", 16)))

        runner().run(bypassDedup = false)

        assertTrue(enviadas.isEmpty())
    }

    @Test
    fun `menor preco historico em reais e gravado e em dolar e ignorado`() = runTest {
        preparar(listOf(jogo("a"), jogo("b")))
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns emptyList()

        fun baixa(
            id: String,
            moeda: String,
        ) = ItadHistoryLowDto(
            id,
            ItadHistoryLowItemDto(shop = ItadShopRefDto(61, "Steam"), price = ItadAmountDto(9.9, currency = moeda), cut = 80),
        )
        coEvery { itad.getHistoryLow(any(), any()) } returns listOf(baixa("a", "BRL"), baixa("b", "USD"))

        runner().run(bypassDedup = false)

        val updates = slot<List<AllTimeLowUpdate>>()
        coVerify { savedGameDao.updateAllTimeLowBatch(capture(updates)) }
        assertEquals(listOf("a"), updates.captured.map { it.gameId })
        assertFalse(
            updates.captured
                .single()
                .atlJson
                .isNullOrBlank(),
        )
    }

    @Test
    fun `o log de envio e gravado antes da notificacao`() = runTest {
        preparar(listOf(jogo("a")), alertaGlobal = alerta(AlertType.MAX_PRICE, 50.0))
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns listOf(precos("a", oferta(40.0)))

        runner().run(bypassDedup = false)

        assertEquals(listOf("gravar", "notificar"), eventos)
    }

    @Test
    fun `notificacoes desativadas nao notificam nem gravam o log`() = runTest {
        notificacoesAtivas = false
        preparar(listOf(jogo("a")), alertaGlobal = alerta(AlertType.MAX_PRICE, 50.0))
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns listOf(precos("a", oferta(40.0)))

        runner().run(bypassDedup = false)

        assertTrue(eventos.isEmpty())
        coVerify(exactly = 0) { alertLogDao.insertAll(any()) }
    }

    @Test
    fun `falha ao notificar desfaz o log e repassa o erro para o worker tentar de novo`() = runTest {
        falhaAoNotificar = IllegalStateException("sem permissão")
        preparar(listOf(jogo("a")), alertaGlobal = alerta(AlertType.MAX_PRICE, 50.0))
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns listOf(precos("a", oferta(40.0)))

        val erro = runCatching { runner().run(bypassDedup = false) }.exceptionOrNull()

        assertTrue(erro is IllegalStateException)
        coVerify { alertLogDao.deleteByIds(listOf(1L)) }
    }

    @Test
    fun `lote que falhou entra no relatorio e os outros seguem`() = runTest {
        val jogos = (0..400).map { jogo("g$it") }
        preparar(jogos, alertaGlobal = alerta(AlertType.MAX_PRICE, 50.0))
        // 401 jogos = lotes de 200, 200 e 1; o segundo (g200..g399) falha.
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } coAnswers {
            val ids = arg<List<String>>(4)
            if ("g200" in ids) throw IOException("sem rede")
            ids.filter { it == "g0" || it == "g400" }.map { precos(it, oferta(40.0)) }
        }

        val relatorio = runner().run(bypassDedup = false)

        assertEquals(3, relatorio.batchesTotal)
        assertEquals(1, relatorio.batchesFailed)
        assertEquals(listOf("g0", "g400"), enviadas.single().map { it.gameId })
    }

    @Test
    fun `snapshot guarda todas as lojas mesmo com alerta restrito a uma loja`() = runTest {
        val soSteam = PriceAlert("a", AlertType.MAX_PRICE, 40.0, listOf(61), true, Instant.EPOCH)
        preparar(listOf(jogo("a")), alertasPorJogo = listOf(soSteam))
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns
            listOf(precos("a", oferta(50.0), oferta(30.0, "GOG", 35)))

        runner().run(bypassDedup = false)

        val updates = slot<List<PriceUpdate>>()
        coVerify { savedGameDao.updatePricesBatch(capture(updates)) }
        val json = updates.captured.single().pricesJson
        assertTrue("o cache deve ter a Steam e a GOG", json.contains("Steam") && json.contains("GOG"))
        assertTrue("o alerta só olha a Steam (R$ 50 > R$ 40): não dispara", enviadas.isEmpty())
        coVerify(exactly = 0) { itad.getPrices(any(), any(), shops = "61", any(), any()) }
    }

    @Test
    fun `alerta restrito a uma loja dispara pelo preco dessa loja e nao pela mais barata`() = runTest {
        val soSteam = PriceAlert("a", AlertType.MAX_PRICE, 55.0, listOf(61), true, Instant.EPOCH)
        preparar(listOf(jogo("a")), alertasPorJogo = listOf(soSteam))
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns
            listOf(precos("a", oferta(50.0), oferta(30.0, "GOG", 35)))

        runner().run(bypassDedup = false)

        val envio = enviadas.single().single()
        assertEquals("Steam", envio.storeName)
        assertEquals(50.0, envio.price, 0.001)
    }

    @Test
    fun `execucao sem falhas gera relatorio limpo`() = runTest {
        preparar(listOf(jogo("a")), alertaGlobal = alerta(AlertType.MAX_PRICE, 50.0))
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns listOf(precos("a", oferta(40.0)))

        val relatorio = runner().run(bypassDedup = false)

        assertEquals(0, relatorio.batchesFailed)
        assertEquals(RunDecision.SUCCESS, relatorio.decide(attempt = 0))
    }

    @Test
    fun `falha parcial pede nova tentativa ate o teto e depois falha com motivo`() {
        val parcial = RunReport(batchesTotal = 3, batchesFailed = 1)

        assertEquals(RunDecision.RETRY, parcial.decide(attempt = 0))
        assertEquals(RunDecision.RETRY, parcial.decide(attempt = MAX_ATTEMPTS - 2))
        assertEquals(RunDecision.FAILURE, parcial.decide(attempt = MAX_ATTEMPTS - 1))
        assertEquals("1 de 3 lotes de preços falharam", parcial.failureReason())
    }

    private fun keyshopDe(valor: Double) = KeyshopPrice(currentPrice = valor, historicalLow = null, currency = "BRL", gameUrl = "")

    @Test
    fun `keyshop antigo e atualizado antes de comparar e o valor novo manda`() = runTest {
        // Gravado a R$ 40 há 3 dias; o GG.deals agora responde R$ 70. O alerta é até R$ 50.
        val tresDias = 3 * 24 * 60 * 60 * 1000L
        preparar(listOf(jogo("a", keyshop = 40.0, keyshopHa = tresDias)), alertaGlobal = alerta(AlertType.MAX_PRICE, 50.0))
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns listOf(precos("a", oferta(60.0)))
        coEvery { gameRepository.getKeyshopPricesBatch(listOf("a")) } returns mapOf("a" to keyshopDe(70.0))

        runner().run(bypassDedup = false)

        assertTrue("R$ 40 é antigo; o preço novo (R$ 70) não atende ao alerta", enviadas.isEmpty())
        coVerify { savedGameDao.updateKeyshopPrice("a", 70.0, "BRL", clock.millis()) }
    }

    @Test
    fun `keyshop com mais de 24h e sem como atualizar e ignorado`() = runTest {
        val doisDias = 2 * 24 * 60 * 60 * 1000L
        preparar(listOf(jogo("a", keyshop = 40.0, keyshopHa = doisDias)), alertaGlobal = alerta(AlertType.MAX_PRICE, 50.0))
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns listOf(precos("a", oferta(60.0)))

        runner().run(bypassDedup = false)

        assertTrue(enviadas.isEmpty())
    }

    @Test
    fun `keyshop atualizado ha menos de 24h e usado mesmo sem nova resposta`() = runTest {
        preparar(listOf(jogo("a", keyshop = 40.0, keyshopHa = 2 * 60 * 60 * 1000L)), alertaGlobal = alerta(AlertType.MAX_PRICE, 50.0))
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns listOf(precos("a", oferta(60.0)))

        runner().run(bypassDedup = false)

        assertEquals("Keyshop", enviadas.single().single().storeName)
    }

    @Test
    fun `jogo que ignora o keyshop nao e consultado no GG deals`() = runTest {
        val ignorando = jogo("a", keyshop = 40.0).copy(ignoreKeyshopFromBestPrice = true)
        preparar(listOf(ignorando), alertaGlobal = alerta(AlertType.MAX_PRICE, 50.0))
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns listOf(precos("a", oferta(60.0)))

        runner().run(bypassDedup = false)

        coVerify(exactly = 0) { gameRepository.getKeyshopPricesBatch(any()) }
        assertTrue(enviadas.isEmpty())
    }

    @Test
    fun `envio atrasado de ontem nao suprime o ciclo de hoje`() = runTest {
        // Ontem a execução saiu 3h atrasada (12:30). Hoje o ciclo começa às 09:00: faz 21h30, menos que 22h.
        val ontemAtrasado = Instant.parse("2026-04-30T12:30:00Z").toEpochMilli()
        preparar(
            listOf(jogo("a")),
            alertaGlobal = alerta(AlertType.MAX_PRICE, 50.0),
            recentes = listOf(registro("a", 40.0, ontemAtrasado)),
        )
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns listOf(precos("a", oferta(40.0)))

        runner().run(bypassDedup = false)

        assertEquals(1, enviadas.size)
    }

    @Test
    fun `mesmo preco no mesmo ciclo nao repete a notificacao`() = runTest {
        preparar(
            listOf(jogo("a")),
            alertaGlobal = alerta(AlertType.MAX_PRICE, 50.0),
            recentes = listOf(registro("a", 40.0, hoje09h)),
        )
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns listOf(precos("a", oferta(40.0)))

        runner().run(bypassDedup = false)

        assertTrue(enviadas.isEmpty())
    }

    @Test
    fun `queda de preco no mesmo ciclo notifica de novo`() = runTest {
        preparar(
            listOf(jogo("a")),
            alertaGlobal = alerta(AlertType.MAX_PRICE, 50.0),
            recentes = listOf(registro("a", 40.0, hoje09h)),
        )
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns listOf(precos("a", oferta(30.0)))

        runner().run(bypassDedup = false)

        assertEquals(30.0, enviadas.single().single().price, 0.001)
    }

    @Test
    fun `aumento de preco no mesmo ciclo nao notifica`() = runTest {
        preparar(
            listOf(jogo("a")),
            alertaGlobal = alerta(AlertType.MAX_PRICE, 50.0),
            recentes = listOf(registro("a", 30.0, hoje09h)),
        )
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns listOf(precos("a", oferta(40.0)))

        runner().run(bypassDedup = false)

        assertTrue(enviadas.isEmpty())
    }

    @Test
    fun `relatorio informa jogos verificados e alertas encontrados`() = runTest {
        preparar(listOf(jogo("a"), jogo("b")), alertaGlobal = alerta(AlertType.MAX_PRICE, 50.0))
        coEvery { itad.getPrices(any(), any(), any(), any(), any()) } returns
            listOf(precos("a", oferta(40.0)), precos("b", oferta(90.0)))

        val relatorio = runner().run(bypassDedup = false)

        assertEquals(2, relatorio.gamesChecked)
        assertEquals(1, relatorio.alertsFound)
    }
}
