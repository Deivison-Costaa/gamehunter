package com.dealhunter.app.core.data.repository.paging

import com.dealhunter.app.core.domain.model.Game
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class GameSearchMergeTest {
    private fun game(id: String) = Game(id = id, title = id, coverUrl = null)

    @Test
    fun `match exato do lookup vai para o topo quando ausente do search`() {
        val search = listOf(game("a"), game("b"))
        val result = mergeExactLookup(search, game("jump-force"))
        assertEquals(listOf("jump-force", "a", "b"), result.map { it.id })
    }

    @Test
    fun `lookup nao duplica quando o jogo ja esta nos resultados do search`() {
        val search = listOf(game("a"), game("b"))
        val result = mergeExactLookup(search, game("b"))
        assertEquals(listOf("a", "b"), result.map { it.id })
    }

    @Test
    fun `lookup nulo mantem os resultados do search intactos`() {
        val search = listOf(game("a"))
        assertSame(search, mergeExactLookup(search, null))
    }
}
