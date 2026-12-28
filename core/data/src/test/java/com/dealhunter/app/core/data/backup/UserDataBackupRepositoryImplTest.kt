package com.dealhunter.app.core.data.backup

import com.dealhunter.app.core.data.database.dao.PriceAlertDao
import com.dealhunter.app.core.data.database.dao.SavedGameDao
import com.dealhunter.app.core.data.database.entity.PriceAlertEntity
import com.dealhunter.app.core.data.database.entity.SavedGameEntity
import com.dealhunter.app.core.domain.repository.BackupImportResult
import com.dealhunter.app.core.domain.repository.InvalidBackupException
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class UserDataBackupRepositoryImplTest {
    private val clock: Clock = Clock.fixed(Instant.parse("2026-05-01T10:00:00Z"), ZoneOffset.UTC)

    /** Um "banco" mínimo em memória por cima dos DAOs, para provar a ida e volta exportar → importar. */
    private class BancoFalso {
        val jogos = linkedMapOf<String, SavedGameEntity>()
        val alertas = linkedMapOf<String, PriceAlertEntity>()
        val savedDao = mockk<SavedGameDao>(relaxed = true)
        val alertDao = mockk<PriceAlertDao>(relaxed = true)

        init {
            coEvery { savedDao.getAllOnce() } answers { jogos.values.toList() }
            coEvery { savedDao.insert(any()) } answers { jogos[firstArg<SavedGameEntity>().gameId] = firstArg() }
            coEvery { alertDao.getAllOnce() } answers { alertas.values.toList() }
            coEvery { alertDao.upsert(any()) } answers { alertas[firstArg<PriceAlertEntity>().gameId] = firstArg() }
        }
    }

    private fun jogo(
        id: String,
        titulo: String,
        nota: String = "",
        tags: String = "[]",
    ) = SavedGameEntity(
        id = id,
        gameId = id,
        title = titulo,
        coverUrl = "https://x/$id.jpg",
        developer = "Dev",
        personalNote = nota,
        savedAt = 1_000L,
        tags = tags,
        ignoreKeyshopFromBestPrice = true,
        prices = """[{"current":"10.0"}]""",
    )

    private fun alerta(id: String) = PriceAlertEntity(
        gameId = id,
        alertType = "MAX_PRICE",
        threshold = 25.5,
        storeIds = "[61,-1]",
        isEnabled = false,
        createdAt = 5L,
    )

    @Test
    fun `exportar e importar num aparelho vazio recria lista notas e alertas`() = runTest {
        val origem = BancoFalso()
        origem.jogos["a"] = jogo("a", "Hades", nota = "jogar no verão", tags = """["roguelike","indie \"x\""]""")
        origem.jogos["b"] = jogo("b", "Celeste")
        origem.alertas["a"] = alerta("a")
        val arquivo = UserDataBackupRepositoryImpl(origem.savedDao, origem.alertDao, clock).exportJson()

        val destino = BancoFalso()
        val r = UserDataBackupRepositoryImpl(destino.savedDao, destino.alertDao, clock).importJson(arquivo)

        assertEquals(BackupImportResult(gamesAdded = 2, gamesSkipped = 0, alertsAdded = 1), r)
        val a = destino.jogos.getValue("a")
        assertEquals("Hades", a.title)
        assertEquals("jogar no verão", a.personalNote)
        assertEquals("""["roguelike","indie \"x\""]""", a.tags)
        assertEquals(true, a.ignoreKeyshopFromBestPrice)
        assertEquals("[]", a.prices)
        assertEquals(1_000L, a.savedAt)
        val al = destino.alertas.getValue("a")
        assertEquals(25.5, al.threshold, 0.0)
        assertEquals("[61,-1]", al.storeIds)
        assertEquals(false, al.isEnabled)
    }

    @Test
    fun `importar nao apaga nem sobrescreve o que ja existe`() = runTest {
        val origem = BancoFalso()
        origem.jogos["a"] = jogo("a", "Hades (do arquivo)", nota = "nota do arquivo")
        origem.alertas["a"] = alerta("a")
        val arquivo = UserDataBackupRepositoryImpl(origem.savedDao, origem.alertDao, clock).exportJson()

        val destino = BancoFalso()
        destino.jogos["a"] = jogo("a", "Hades (local)", nota = "minha nota local")
        destino.jogos["z"] = jogo("z", "Outro jogo")
        destino.alertas["a"] = alerta("a").copy(threshold = 9.0)
        val r = UserDataBackupRepositoryImpl(destino.savedDao, destino.alertDao, clock).importJson(arquivo)

        assertEquals(BackupImportResult(gamesAdded = 0, gamesSkipped = 1, alertsAdded = 0), r)
        assertEquals("minha nota local", destino.jogos.getValue("a").personalNote)
        assertEquals(setOf("a", "z"), destino.jogos.keys)
        assertEquals(9.0, destino.alertas.getValue("a").threshold, 0.0)
    }

    @Test
    fun `arquivo invalido nao grava nada`() = runTest {
        val destino = BancoFalso()
        val repo = UserDataBackupRepositoryImpl(destino.savedDao, destino.alertDao, clock)
        val comUmJogoInvalido =
            """{"app":"gamehunter","version":1,"games":[{"gameId":"a","title":"ok"},{"gameId":"","title":"x"}]}"""

        assertThrows(InvalidBackupException::class.java) {
            kotlinx.coroutines.runBlocking { repo.importJson(comUmJogoInvalido) }
        }

        coVerify(exactly = 0) { destino.savedDao.insert(any()) }
        coVerify(exactly = 0) { destino.alertDao.upsert(any()) }
    }

    @Test
    fun `alerta de jogo que nao esta na lista e ignorado`() = runTest {
        val destino = BancoFalso()
        val texto = """{"app":"gamehunter","version":1,"alerts":[{"gameId":"fantasma","type":"MAX_PRICE","threshold":10.0}]}"""

        val r = UserDataBackupRepositoryImpl(destino.savedDao, destino.alertDao, clock).importJson(texto)

        assertEquals(0, r.alertsAdded)
        assertEquals(emptyMap<String, PriceAlertEntity>(), destino.alertas)
    }
}
