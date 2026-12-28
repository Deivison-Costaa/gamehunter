package com.dealhunter.app.core.data.backup

import com.dealhunter.app.core.domain.repository.InvalidBackupException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class UserDataBackupCodecTest {
    private val completo =
        UserDataBackup(
            exportedAt = 1_700_000_000_000L,
            games =
                listOf(
                    BackupGame("g1", "Hades", "https://x/c.jpg", "Supergiant", "jogar no verão", listOf("roguelike"), 123L, true),
                    BackupGame("g2", "Celeste"),
                ),
            alerts =
                listOf(
                    BackupAlert("g1", "MAX_PRICE", 29.9, listOf(61, -1), true),
                    BackupAlert("g2", "PERCENTAGE", 50.0, emptyList(), false),
                ),
        )

    @Test
    fun `ida e volta devolve exatamente o mesmo conteudo`() {
        assertEquals(completo, UserDataBackupCodec.decode(UserDataBackupCodec.encode(completo)))
    }

    @Test
    fun `campos desconhecidos de versoes futuras compativeis sao ignorados`() {
        val texto = """{"app":"gamehunter","version":1,"extra":"x","games":[{"gameId":"g","title":"T","novo":1}]}"""

        assertEquals(1, UserDataBackupCodec.decode(texto).games.size)
    }

    @Test
    fun `texto que nao e json e recusado`() {
        assertThrows(InvalidBackupException::class.java) { UserDataBackupCodec.decode("isto nao e json") }
        assertThrows(InvalidBackupException::class.java) { UserDataBackupCodec.decode("") }
    }

    @Test
    fun `json de outro app e recusado`() {
        assertThrows(InvalidBackupException::class.java) { UserDataBackupCodec.decode("""{"app":"outro","version":1}""") }
    }

    @Test
    fun `versao mais nova que a suportada e recusada com mensagem clara`() {
        val e = assertThrows(InvalidBackupException::class.java) {
            UserDataBackupCodec.decode("""{"app":"gamehunter","version":99}""")
        }
        assertEquals(true, e.message!!.contains("mais nova"))
    }

    @Test
    fun `jogo sem id ou titulo e alerta invalido sao recusados`() {
        val casos =
            listOf(
                """{"games":[{"gameId":"","title":"T"}]}""",
                """{"games":[{"gameId":"g","title":" "}]}""",
                """{"alerts":[{"gameId":"g","type":"OUTRO","threshold":1.0}]}""",
                """{"alerts":[{"gameId":"g","type":"MAX_PRICE","threshold":-1.0}]}""",
                """{"alerts":[{"gameId":"g","type":"PERCENTAGE","threshold":150.0}]}""",
                """{"alerts":[{"gameId":"","type":"MAX_PRICE","threshold":1.0}]}""",
            )
        for (c in casos) {
            assertThrows(c, InvalidBackupException::class.java) { UserDataBackupCodec.decode(c) }
        }
    }

    @Test
    fun `lista maior que o limite e recusada`() {
        val jogos = (1..UserDataBackupCodec.MAX_ENTRIES + 1).map { BackupGame("g$it", "J$it") }

        assertThrows(InvalidBackupException::class.java) {
            UserDataBackupCodec.decode(UserDataBackupCodec.encode(UserDataBackup(games = jogos)))
        }
    }
}
