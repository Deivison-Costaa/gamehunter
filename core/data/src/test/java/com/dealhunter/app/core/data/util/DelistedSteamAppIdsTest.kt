package com.dealhunter.app.core.data.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DelistedSteamAppIdsTest {
    @Test
    fun `resolve jogos deslistados a partir do recurso`() {
        // Casos centrais: jogos deslistados da Steam para os quais o ITAD devolve appid null.
        assertEquals(252950, DelistedSteamAppIds.lookup("Rocket League"))
        assertEquals(816020, DelistedSteamAppIds.lookup("Jump Force"))
        assertEquals(224060, DelistedSteamAppIds.lookup("Deadpool"))
        assertEquals(12100, DelistedSteamAppIds.lookup("Grand Theft Auto III"))
    }

    @Test
    fun `lookup ignora caixa, marcas e espacos`() {
        assertEquals(252950, DelistedSteamAppIds.lookup("rocket league"))
        assertEquals(252950, DelistedSteamAppIds.lookup("ROCKET LEAGUE"))
        assertEquals(252950, DelistedSteamAppIds.lookup("  Rocket League®  "))
    }

    @Test
    fun `lookup ignora prefixo The`() {
        // "The" é descartado dos dois lados, então com ou sem o prefixo casa o mesmo jogo.
        assertEquals(24830, DelistedSteamAppIds.lookup("The Godfather II"))
        assertEquals(24830, DelistedSteamAppIds.lookup("Godfather II"))
    }

    @Test
    fun `jogo nao deslistado ou desconhecido retorna null`() {
        assertNull(DelistedSteamAppIds.lookup("Half-Life 2"))
        assertNull(DelistedSteamAppIds.lookup("Um Jogo Que Nao Existe"))
    }

    @Test
    fun `titulo em branco retorna null`() {
        assertNull(DelistedSteamAppIds.lookup(""))
        assertNull(DelistedSteamAppIds.lookup("   "))
    }
}
