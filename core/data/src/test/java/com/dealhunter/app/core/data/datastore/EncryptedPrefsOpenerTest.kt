package com.dealhunter.app.core.data.datastore

import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.security.GeneralSecurityException
import javax.crypto.AEADBadTagException

class EncryptedPrefsOpenerTest {
    private val aberto: SharedPreferences = MemorySharedPreferences()
    private var apagou = 0
    private var esperas = 0

    private fun opener(vararg falhas: Exception): EncryptedPrefsOpener {
        val fila = ArrayDeque(falhas.toList())
        return EncryptedPrefsOpener(
            build = { fila.removeFirstOrNull()?.let { throw it } ?: aberto },
            deleteStored = { apagou++ },
            sleep = { esperas++ },
        )
    }

    @Test
    fun `abre direto sem apagar nada quando esta tudo bem`() {
        val r = opener().open()

        assertSame(aberto, r.prefs)
        assertTrue(r.encrypted)
        assertEquals(0, apagou)
    }

    @Test
    fun `corrupcao real apaga uma vez e reabre`() {
        val r = opener(AEADBadTagException("tag")).open()

        assertTrue(r.encrypted)
        assertEquals(1, apagou)
    }

    @Test
    fun `keyset ou keystore invalido tambem contam como corrupcao`() {
        opener(GeneralSecurityException("keystore")).open()
        opener(RuntimeException("falha", GeneralSecurityException("causa"))).open()

        assertEquals(2, apagou)
    }

    @Test
    fun `falha transitoria tenta de novo e nunca apaga as chaves`() {
        val r = opener(IOException("disco ocupado"), IOException("disco ocupado")).open()

        assertTrue(r.encrypted)
        assertEquals(0, apagou)
        assertEquals(2, esperas)
    }

    @Test
    fun `falha transitoria persistente cai para memoria sem apagar nem gravar em texto puro`() {
        val r = opener(IOException("1"), IOException("2"), IOException("3"), IOException("4")).open()

        assertFalse(r.encrypted)
        assertEquals(0, apagou)
        assertNull(r.prefs.getString("itad_key", null))
    }

    @Test
    fun `corrupcao que persiste depois de apagar cai para memoria`() {
        val r = opener(AEADBadTagException("1"), AEADBadTagException("2")).open()

        assertFalse(r.encrypted)
        assertEquals(1, apagou)
    }

    @Test
    fun `armazenamento em memoria guarda e remove valores`() {
        val m = MemorySharedPreferences()
        m.edit().putString("k", "v").apply()
        assertEquals("v", m.getString("k", null))
        m.edit().remove("k").apply()
        assertFalse(m.contains("k"))
    }

    @Test
    fun `migracao copia as chaves do arquivo antigo sem sobrescrever e esvazia o antigo`() {
        val plain = MemorySharedPreferences().apply { edit().putString("itad_key", "antiga").putString("rawg_key", "r").apply() }
        val cifrado = MemorySharedPreferences().apply { edit().putString("itad_key", "nova").apply() }

        migratePlainPrefs(plain, cifrado)

        assertEquals("nova", cifrado.getString("itad_key", null))
        assertEquals("r", cifrado.getString("rawg_key", null))
        assertTrue(plain.all.isEmpty())
    }
}
