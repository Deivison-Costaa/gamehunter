package com.dealhunter.app.core.data.util

/**
 * Steam App IDs de jogos deslistados da Steam para os quais o ITAD nao devolve appid
 * (games/info/v2 -> appid null). Sem o appid, o app perde keyshop (GG.deals), reviews
 * Steam, ProtonDB, players e conquistas — todos indexados por Steam App ID.
 *
 * Fonte: lista "delisted from Steam" da PCGamingWiki (query Cargo, campo Steam_AppID),
 * com dedup estrutural (descarta appid usado por mais de um titulo e vice-versa, que sao
 * erros de wiki). Os dados ficam em `resources/delisted_steam_appids.tsv` (titulo<TAB>appid)
 * — fora do codigo para nao estourar o limite de bytecode por metodo da JVM. Ver memoria
 * ggdeals-keyshop-traps.
 *
 * O override so e consultado quando o ITAD nao traz appid, entao incluir um jogo que voltou
 * a Steam e inofensivo (o appid do ITAD tem precedencia).
 */
object DelistedSteamAppIds {
    private const val RESOURCE = "/delisted_steam_appids.tsv"

    private val byTitle: Map<String, Int> by lazy { load() }

    /** Steam App ID para [title] entre os deslistados conhecidos, ou null. */
    fun lookup(title: String): Int? = title.takeIf { it.isNotBlank() }?.let { byTitle[normalize(it)] }

    private fun load(): Map<String, Int> {
        val stream = javaClass.getResourceAsStream(RESOURCE) ?: return emptyMap()
        return stream.bufferedReader().useLines { lines ->
            lines
                .mapNotNull { line ->
                    val tab = line.indexOf('\t')
                    if (tab <= 0) return@mapNotNull null
                    val appId = line.substring(tab + 1).trim().toIntOrNull() ?: return@mapNotNull null
                    normalize(line.substring(0, tab)) to appId
                }.toMap()
        }
    }

    private val trademarks = Regex("[®™©]")
    private val yearSuffix = Regex("\\(\\d{4}\\)")
    private val nonAlnum = Regex("[^a-z0-9]+")

    // Mesma normalizacao aplicada as chaves (load) e ao titulo do ITAD (lookup): minusculo,
    // sem marcas/ano/pontuacao, sem "the". Garante match estavel entre as duas fontes.
    private fun normalize(title: String): String = title
        .lowercase()
        .replace(trademarks, "")
        .replace(yearSuffix, " ")
        .replace(nonAlnum, " ")
        .split(" ")
        .filter { it.isNotEmpty() && it != "the" }
        .joinToString(" ")
}
