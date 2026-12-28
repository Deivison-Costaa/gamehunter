package com.dealhunter.app.core.data.datastore

import androidx.datastore.core.CorruptionException
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class PreferencesCorruptionTest {
    @get:Rule
    val pasta = TemporaryFolder()

    private val escopo = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var arquivo: File

    private val chave = stringPreferencesKey("deals_view_mode")

    @Before
    fun setUp() {
        arquivo = File(pasta.root, "prefs.preferences_pb")
        // Bytes que não formam um protobuf válido: é como o arquivo fica depois de uma gravação interrompida.
        arquivo.writeBytes(ByteArray(32) { 0xFF.toByte() })
    }

    @After
    fun tearDown() {
        escopo.cancel()
    }

    @Test
    fun `sem o handler a leitura de arquivo corrompido lanca excecao`() {
        val dataStore = PreferenceDataStoreFactory.create(scope = escopo, produceFile = { arquivo })

        assertThrows(CorruptionException::class.java) { runBlocking { dataStore.data.first() } }
    }

    @Test
    fun `com o handler compartilhado o arquivo corrompido vira preferencias vazias`() {
        val dataStore =
            PreferenceDataStoreFactory.create(
                corruptionHandler = preferencesCorruptionHandler,
                scope = escopo,
                produceFile = { arquivo },
            )

        val leitura = runBlocking { dataStore.data.first() }

        assertNull(leitura[chave])
    }

    @Test
    fun `depois da restauracao as gravacoes voltam a funcionar`() {
        val dataStore =
            PreferenceDataStoreFactory.create(
                corruptionHandler = preferencesCorruptionHandler,
                scope = escopo,
                produceFile = { arquivo },
            )

        val leitura =
            runBlocking {
                dataStore.edit { it[chave] = "LIST" }
                dataStore.data.first()[chave]
            }

        assertEquals("LIST", leitura)
    }
}
