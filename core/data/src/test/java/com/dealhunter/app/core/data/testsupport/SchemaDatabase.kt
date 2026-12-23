package com.dealhunter.app.core.data.testsupport

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.sql.Connection
import java.sql.DriverManager

/**
 * SQLite em memória (JVM) com as tabelas do schema Room mais recente exportado em
 * `core/data/schemas`. Serve para executar o SQL real dos DAOs sem aparelho nem Robolectric.
 */
class SchemaDatabase : AutoCloseable {
    val conexao: Connection =
        DriverManager.getConnection("jdbc:sqlite::memory:").also { c ->
            c.createStatement().use { it.execute("PRAGMA foreign_keys=ON") }
            criaTabelas(c, versaoMaisRecente())
        }

    /** Executa [sql] do Room (parâmetros `:nome`) trocando-os por `?`, na ordem em que aparecem. */
    fun executa(
        sql: String,
        vararg parametros: Any,
    ) {
        conexao.prepareStatement(sql.replace(Regex(":\\w+"), "?")).use { st ->
            parametros.forEachIndexed { i, valor -> st.setObject(i + 1, valor) }
            st.execute()
        }
    }

    fun executaDireto(sql: String) = conexao.createStatement().use { it.execute(sql) }

    fun coluna(
        sql: String,
        nome: String,
    ): List<String> {
        val valores = mutableListOf<String>()
        conexao.createStatement().use { st ->
            st.executeQuery(sql).use { rs ->
                while (rs.next()) valores += rs.getString(nome)
            }
        }
        return valores
    }

    override fun close() = conexao.close()

    private companion object {
        init {
            Class.forName("org.sqlite.JDBC")
        }

        fun pastaDeSchemas() = File("schemas/com.dealhunter.app.core.data.database.DealHunterDatabase")

        fun versaoMaisRecente(): Int = pastaDeSchemas()
            .listFiles { f -> f.extension == "json" }
            .orEmpty()
            .maxOf { it.nameWithoutExtension.toInt() }

        fun criaTabelas(
            conexao: Connection,
            versao: Int,
        ) {
            val raiz = Json.parseToJsonElement(File(pastaDeSchemas(), "$versao.json").readText()).jsonObject
            raiz
                .getValue("database")
                .jsonObject
                .getValue("entities")
                .jsonArray
                .forEach { elemento ->
                    val entidade = elemento.jsonObject
                    val tabela = entidade.getValue("tableName").jsonPrimitive.content
                    conexao.createStatement().use { st ->
                        st.execute(
                            entidade
                                .getValue("createSql")
                                .jsonPrimitive.content
                                .replace("\${TABLE_NAME}", tabela),
                        )
                    }
                }
        }
    }
}
