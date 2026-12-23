package com.dealhunter.app.core.data.database.dao

import com.dealhunter.app.core.data.testsupport.SchemaDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** Executa o SQL real de consultas dos DAOs contra o schema exportado, num SQLite em memória. */
class DaoQueriesTest {
    private lateinit var db: SchemaDatabase

    @Before
    fun setUp() {
        db = SchemaDatabase()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun jogoEmCache(
        id: String,
        cachedAt: Long,
    ) = db.executaDireto(
        "INSERT INTO games (id, title, developer, publisher, shortDescription, description, minimumRequirements, " +
            "recommendedRequirements, genres, tags, criticTier, screenshotUrls, trailerUrls, trailers, steamCategories, " +
            "achievementsTotal, achievementsHighlighted, cachedAt) " +
            "VALUES ('$id', 'Jogo $id', '', '', '', '', '', '', '[]', '[]', 'UNKNOWN', '[]', '[]', '[]', '[]', 0, '[]', $cachedAt)",
    )

    private fun jogoSalvo(gameId: String) = db.executaDireto(
        "INSERT INTO saved_games (id, gameId, title, developer, description, prices, criticTier, personalNote, savedAt, " +
            "hasFreshPrices, tags, keyshopUpdatedAt, ignoreKeyshopFromBestPrice) " +
            "VALUES ('s-$gameId', '$gameId', 'Jogo $gameId', '', '', '[]', 'UNKNOWN', '', 0, 0, '[]', 0, 0)",
    )

    private fun alerta(gameId: String) = db.executaDireto(
        "INSERT INTO price_alerts (gameId, alertType, threshold, storeIds, isEnabled, createdAt) " +
            "VALUES ('$gameId', 'MAX_PRICE', 10, '[]', 1, 0)",
    )

    @Test
    fun `poda do cache de jogos apaga o antigo nao salvo e preserva o salvo e o recente`() {
        jogoEmCache("antigo-salvo", cachedAt = 10)
        jogoEmCache("antigo-solto", cachedAt = 10)
        jogoEmCache("recente-solto", cachedAt = 1_000)
        jogoSalvo("antigo-salvo")

        db.executa(GameDao.DELETE_CACHED_BEFORE_SQL, 500L)

        assertEquals(listOf("antigo-salvo", "recente-solto"), db.coluna("SELECT id FROM games ORDER BY id", "id"))
    }

    @Test
    fun `remover o alerta de um jogo nao toca nos alertas dos outros`() {
        alerta("a")
        alerta("b")

        db.executa(SavedGameDao.DELETE_ALERT_BY_GAME_ID_SQL, "a")

        assertEquals(listOf("b"), db.coluna("SELECT gameId FROM price_alerts", "gameId"))
    }
}
