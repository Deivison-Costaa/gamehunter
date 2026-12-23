package com.dealhunter.app.core.data.di

import androidx.sqlite.db.SupportSQLiteDatabase
import io.mockk.every
import io.mockk.mockk
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import java.io.File
import java.sql.Connection
import java.sql.DriverManager
import java.sql.ResultSet

/**
 * Executa as migrações do Room contra um SQLite em memória (JVM) e compara o resultado com os
 * schemas exportados em `core/data/schemas`. Protege a cadeia de migração sem precisar de aparelho.
 */
class MigrationChainTest {
    private val conexoes = mutableListOf<Connection>()

    @Before
    fun setUp() {
        Class.forName("org.sqlite.JDBC")
    }

    @After
    fun tearDown() {
        conexoes.forEach { runCatching { it.close() } }
    }

    private fun novaConexao(): Connection = DriverManager.getConnection("jdbc:sqlite::memory:").also {
        it.createStatement().use { st -> st.execute("PRAGMA foreign_keys=ON") }
        conexoes += it
    }

    /** Banco do Room falso que repassa o SQL das migrações para o SQLite em memória. */
    private fun bancoFalso(conexao: Connection): SupportSQLiteDatabase = mockk(relaxed = true) {
        every { execSQL(any<String>()) } answers {
            conexao.createStatement().use { it.execute(firstArg<String>()) }
            Unit
        }
    }

    private fun arquivosDeSchema(): Map<Int, File> {
        val pasta = File("schemas/com.dealhunter.app.core.data.database.DealHunterDatabase")
        return pasta
            .listFiles { f -> f.extension == "json" }
            .orEmpty()
            .associateBy { it.nameWithoutExtension.toInt() }
    }

    private fun entidades(versao: Int): JsonArray {
        val arquivo = arquivosDeSchema().getValue(versao)
        val raiz = Json.parseToJsonElement(arquivo.readText()).jsonObject
        return raiz
            .getValue("database")
            .jsonObject
            .getValue("entities")
            .jsonArray
    }

    private fun criaTabelaDoSchema(
        conexao: Connection,
        entidade: JsonObject,
    ) {
        val tabela = entidade.getValue("tableName").jsonPrimitive.content
        conexao.createStatement().use { st ->
            st.execute(
                entidade
                    .getValue("createSql")
                    .jsonPrimitive.content
                    .replace("\${TABLE_NAME}", tabela),
            )
            entidade["indices"]?.jsonArray?.forEach { indice ->
                val sql = indice.jsonObject
                    .getValue("createSql")
                    .jsonPrimitive.content
                st.execute(sql.replace("\${TABLE_NAME}", tabela))
            }
        }
    }

    private fun criaBancoDoSchema(
        conexao: Connection,
        versao: Int,
    ) {
        entidades(versao).forEach { criaTabelaDoSchema(conexao, it.jsonObject) }
    }

    private fun <T : Any> Connection.consulta(
        sql: String,
        mapeia: (ResultSet) -> T?,
    ): List<T> {
        val linhas = mutableListOf<T>()
        createStatement().use { st ->
            st.executeQuery(sql).use { rs ->
                generateSequence { rs.takeIf { it.next() } }.mapNotNullTo(linhas) { mapeia(it) }
            }
        }
        return linhas
    }

    private fun descreve(
        conexao: Connection,
        tabela: String,
    ): Set<String> {
        val colunas =
            conexao.consulta("PRAGMA table_info(`$tabela`)") { rs ->
                "coluna ${rs.getString("name")} ${rs.getString("type")} notnull=${rs.getInt("notnull")} pk=${rs.getInt("pk")}"
            }
        val indices =
            conexao.consulta("PRAGMA index_list(`$tabela`)") { rs ->
                val nome = rs.getString("name")
                "indice $nome unique=${rs.getInt("unique")}".takeUnless { nome.startsWith("sqlite_autoindex") }
            }
        val chavesEstrangeiras =
            conexao.consulta("PRAGMA foreign_key_list(`$tabela`)") { rs ->
                "fk ${rs.getString("from")}->${rs.getString("table")}.${rs.getString("to")} onDelete=${rs.getString("on_delete")}"
            }
        return (colunas + indices + chavesEstrangeiras).toSet()
    }

    private fun tabelasDoRoom(versao: Int): List<String> = entidades(versao).map {
        it.jsonObject
            .getValue("tableName")
            .jsonPrimitive.content
    }

    @Test
    fun `as migracoes formam uma cadeia contigua ate a versao mais recente do schema`() {
        val ordenadas = ALL_MIGRATIONS_ORDENADAS
        ordenadas.forEachIndexed { i, m ->
            assertEquals("migracao ${m.startVersion}->${m.endVersion} fora de ordem", i + 1, m.startVersion)
            assertEquals(m.startVersion + 1, m.endVersion)
        }
        assertEquals(arquivosDeSchema().keys.max(), ordenadas.last().endVersion)
    }

    @Test
    fun `cadeia da versao 9 a mais recente deixa o esquema igual ao exportado`() {
        val ultima = arquivosDeSchema().keys.max()
        val migrado = novaConexao().also { criaBancoDoSchema(it, 9) }
        val db = bancoFalso(migrado)

        ALL_MIGRATIONS_ORDENADAS.filter { it.startVersion >= 9 }.forEach { it.migrate(db) }

        val esperado = novaConexao().also { criaBancoDoSchema(it, ultima) }
        tabelasDoRoom(ultima).forEach { tabela ->
            assertEquals("esquema da tabela $tabela", descreve(esperado, tabela), descreve(migrado, tabela))
        }
    }

    @Test
    fun `migracao 2 para 3 acrescenta as colunas de alert_log e preserva as linhas`() {
        val conexao = novaConexao()
        // alert_log na versão 2, antes de 54e2a2d acrescentar 6 colunas à entidade.
        conexao.createStatement().use { st ->
            st.execute(
                "CREATE TABLE alert_log (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, gameId TEXT NOT NULL, " +
                    "gameName TEXT NOT NULL, currentPrice REAL NOT NULL, channels TEXT NOT NULL, sentAt INTEGER NOT NULL)",
            )
            st.execute("INSERT INTO alert_log (gameId, gameName, currentPrice, channels, sentAt) VALUES ('g1', 'Jogo', 19.9, '[]', 1000)")
        }

        ALL_MIGRATIONS_ORDENADAS.first { it.startVersion == 2 }.migrate(bancoFalso(conexao))

        val esperado = novaConexao().also { criaBancoDoSchema(it, 9) }
        for (tabela in listOf("alert_log", "price_alerts")) {
            assertEquals("tabela $tabela", colunas(esperado, tabela), colunas(conexao, tabela))
        }
        val linhas =
            conexao.consulta("SELECT gameId, sentAt, storeName, discount FROM alert_log") { rs ->
                "${rs.getString("gameId")}|${rs.getLong("sentAt")}|${rs.getString("storeName")}|${rs.getInt("discount")}"
            }
        assertEquals(listOf("g1|1000||0"), linhas)
    }

    @Test
    fun `migracao 21 para 22 acrescenta keyshopUpdatedAt zerado e preserva os jogos salvos`() {
        val conexao = novaConexao().also { criaBancoDoSchema(it, 21) }
        conexao.createStatement().use { st ->
            st.execute(
                "INSERT INTO saved_games (id, gameId, title, developer, description, prices, personalNote, savedAt, " +
                    "hasFreshPrices, tags, keyshopPrice, keyshopCurrency, ignoreKeyshopFromBestPrice, criticTier) " +
                    "VALUES ('s1', 'g1', 'Jogo', '', '', '[]', '', 1000, 0, '[]', 40.0, 'BRL', 0, 'UNKNOWN')",
            )
        }

        ALL_MIGRATIONS_ORDENADAS.first { it.startVersion == 21 }.migrate(bancoFalso(conexao))

        val linhas =
            conexao.consulta("SELECT gameId, keyshopPrice, keyshopUpdatedAt FROM saved_games") { rs ->
                "${rs.getString("gameId")}|${rs.getDouble("keyshopPrice")}|${rs.getLong("keyshopUpdatedAt")}"
            }
        assertEquals(listOf("g1|40.0|0"), linhas)
    }

    @Test
    fun `migracao 22 para 23 descarta as 4 tabelas sem uso e preserva jogos salvos e alertas`() {
        val conexao = novaConexao().also { criaBancoDoSchema(it, 22) }
        conexao.createStatement().use { st ->
            st.execute(
                "INSERT INTO saved_games (id, gameId, title, developer, description, prices, personalNote, savedAt, " +
                    "hasFreshPrices, tags, ignoreKeyshopFromBestPrice, criticTier, keyshopUpdatedAt) " +
                    "VALUES ('s1', 'g1', 'Jogo', '', '', '[]', 'nota', 1000, 0, '[]', 0, 'UNKNOWN', 0)",
            )
            st.execute(
                "INSERT INTO price_alerts (gameId, alertType, threshold, storeIds, isEnabled, createdAt) " +
                    "VALUES ('g1', 'MAX_PRICE', 25.0, '[]', 1, 5)",
            )
            st.execute("INSERT INTO search_history (query, searchedAt) VALUES ('hades', 1)")
        }

        ALL_MIGRATIONS_ORDENADAS.first { it.startVersion == 22 }.migrate(bancoFalso(conexao))

        val tabelas =
            conexao.consulta("SELECT name FROM sqlite_master WHERE type = 'table'") { it.getString("name") }
        for (descartada in listOf("deals", "wishlist", "search_history", "price_history")) {
            assertFalse("a tabela $descartada deveria ter sido descartada", descartada in tabelas)
        }
        val salvos = conexao.consulta("SELECT gameId, personalNote FROM saved_games") { "${it.getString(1)}|${it.getString(2)}" }
        assertEquals(listOf("g1|nota"), salvos)
        val alertas = conexao.consulta("SELECT gameId, threshold FROM price_alerts") { "${it.getString(1)}|${it.getDouble(2)}" }
        assertEquals(listOf("g1|25.0"), alertas)
    }

    private fun colunas(
        conexao: Connection,
        tabela: String,
    ): Set<String> = descreve(conexao, tabela).filter { it.startsWith("coluna ") }.toSet()

    private companion object {
        val ALL_MIGRATIONS_ORDENADAS = DatabaseModule.ALL_MIGRATIONS.sortedBy { it.startVersion }
    }
}
