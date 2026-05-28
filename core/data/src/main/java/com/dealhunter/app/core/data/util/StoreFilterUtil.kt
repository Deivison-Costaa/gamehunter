package com.dealhunter.app.core.data.util

import com.dealhunter.app.core.domain.model.Price

/**
 * Verifica se a string de moeda (vinda de DTOs ITAD/Steam) bate com a esperada.
 * Aceita case-insensitive. `null` ou vazio retorna `false` — entries sem moeda declarada
 * são tratadas como inválidas pra evitar comparações aritméticas ambíguas.
 *
 * Uso: filtrar deals/lows da ITAD que ocasionalmente vêm em USD quando uma loja não tem
 * cobertura BRL (ex: Humble Store no Cyberpunk 2077). Tratá-los como BRL produziria ATL
 * fantasma (US$ 20.99 lido como R$ 20,99).
 */
fun String?.isInCurrency(expected: String): Boolean = expected.equals(this, ignoreCase = true)

/** Chaves das lojas controladas pelo usuário em Configurações → Lojas e Plataformas. */
object ExcludedStoreKeys {
    const val EPIC = "epic"
    const val GOG = "gog"
    const val UBISOFT = "ubisoft"
    const val EA = "ea"
    const val BLIZZARD = "blizzard"
    const val MICROSOFT = "microsoft"
    const val ROCKSTAR = "rockstar"
    const val DRM_FREE = "drm_free"

    /** Lista ordenada para exibição na UI. */
    val ALL: List<Pair<String, String>> = listOf(
        EPIC to "Epic Games Store",
        GOG to "GOG",
        UBISOFT to "Ubisoft Connect",
        EA to "EA App / Origin",
        BLIZZARD to "Battle.net",
        MICROSOFT to "Microsoft Store",
        ROCKSTAR to "Rockstar",
        DRM_FREE to "DRM Free",
    )
}

/**
 * Mapeia um nome de loja (lowercase) para a chave em [ExcludedStoreKeys], ou `null`
 * se a loja não corresponde a nenhuma plataforma controlada (keyshops, itch.io, etc.).
 */
private fun shopNameToStoreKey(name: String): String? = when {
    name.contains("epic") -> ExcludedStoreKeys.EPIC
    name.contains("gog") -> ExcludedStoreKeys.GOG
    name.contains("ubisoft") || name.contains("uplay") -> ExcludedStoreKeys.UBISOFT
    name.contains("ea app") || name.contains("ea store") || name.contains("origin") -> ExcludedStoreKeys.EA
    name.contains("blizzard") || name.contains("battle.net") -> ExcludedStoreKeys.BLIZZARD
    name.contains("microsoft") || name.contains("xbox") -> ExcludedStoreKeys.MICROSOFT
    name.contains("rockstar") || name.contains("social club") -> ExcludedStoreKeys.ROCKSTAR
    else -> null
}

/**
 * Mapeia um token de DRM individual (lowercase) para a chave em [ExcludedStoreKeys],
 * ou `null` se for Steam (sempre permitido) ou DRM desconhecido (Humble, itch.io, etc.).
 *
 * **Importante:** "epic" é incluído aqui porque chaves Epic são revendidas por terceiros
 * (Humble Store, GMG, Fanatical) com `shop.name` da loja revendedora e `drm.name = "Epic..."`.
 * Sem este branch, o filtro vazaria deals Epic quando o usuário desativasse Epic.
 */
private fun drmTokenToStoreKey(drmToken: String): String? = when {
    drmToken.contains("steam") -> null
    drmToken.contains("epic") -> ExcludedStoreKeys.EPIC
    drmToken.contains("gog") || drmToken.contains("galaxy") -> ExcludedStoreKeys.GOG
    drmToken.contains("ubisoft") || drmToken.contains("uplay") -> ExcludedStoreKeys.UBISOFT
    drmToken.contains("ea") || drmToken.contains("origin") -> ExcludedStoreKeys.EA
    drmToken.contains("blizzard") || drmToken.contains("battle") -> ExcludedStoreKeys.BLIZZARD
    drmToken.contains("xbox") || drmToken.contains("microsoft") -> ExcludedStoreKeys.MICROSOFT
    drmToken.contains("rockstar") || drmToken.contains("social club") -> ExcludedStoreKeys.ROCKSTAR
    drmToken.contains("drm free") || drmToken.contains("drm-free") || drmToken.contains("drmfree") -> ExcludedStoreKeys.DRM_FREE
    else -> null
}

/**
 * Retorna o DRM canônico inferido a partir do publisher do jogo, ou `null` se não houver
 * correspondência com plataformas proprietárias. Usado como fallback quando o ITAD não
 * declara `drm` para um deal — assume-se que o resgate ocorrerá no launcher do publisher
 * (ex.: GTA V Enhanced na Humble Store sem DRM declarado → "Rockstar Games Launcher").
 *
 * Heurística aplicada apenas em telas que conhecem o `Game.publisher` (GameDetail).
 * Lista intencionalmente conservadora para minimizar falsos positivos em jogos cross-platform.
 */
fun publisherInferredDrm(publisher: String): String? {
    if (publisher.isBlank()) return null
    val p = publisher.lowercase()
    return when {
        p.contains("rockstar") -> "Rockstar Games Launcher"
        p.contains("ubisoft") -> "Ubisoft Connect"
        p.contains("electronic arts") -> "EA App"
        p.contains("activision") || p.contains("blizzard") -> "Battle.net"
        p.contains("xbox game studios") || p.contains("microsoft studios") -> "Microsoft Store"
        p.contains("epic games") -> "Epic Games Store"
        p.contains("cd projekt") -> "GOG Galaxy"
        else -> null
    }
}

/**
 * Pós-filtro: para [prices] sem DRM declarado pelo ITAD, infere o DRM efetivo a partir do
 * [publisher] do jogo e reaplica [isShopAllowed]. Preços com DRM declarado passam sem mudança.
 *
 * **Importante:** a inferência só dispara para lojas **não-canônicas** (keyshops genéricas
 * como Humble, GMG, Fanatical, Nuuvem, Direct2Drive, etc.). Lojas canônicas — Steam, Epic,
 * GOG, Ubisoft, EA, Blizzard, Microsoft, Rockstar — com DRM vazio são confiáveis pelo nome:
 * o DRM implícito é a própria plataforma. Inferir DRM pelo publisher nesses casos quebraria
 * deals legítimos (ex.: deal Steam de GTA V Enhanced com `drm = ""` no ITAD seria bloqueado
 * por inferência "Rockstar Games Launcher" se Rockstar estivesse desativado).
 *
 * Usado em superfícies que conhecem o publisher (GameDetail, PriceAlertWorker via lookup
 * no GameDao) para cobrir o caso de keyshops vendendo jogos com DRM proprietário sem
 * declarar `drm` no ITAD (ex.: GTA V Enhanced/RDR2 na Humble Store).
 */
fun applyPublisherInferenceToPrices(
    prices: List<Price>,
    publisher: String,
    disabledStores: Set<String>,
): List<Price> {
    if (disabledStores.isEmpty()) return prices
    val inferredDrm = publisherInferredDrm(publisher) ?: return prices
    return prices.filter { price ->
        if (price.drm.isNotBlank()) return@filter true
        // Lojas canônicas: DRM vazio é o caso default seguro — não infere.
        // Steam não está em `shopNameToStoreKey` (sempre permitida), então tem check explícito.
        val name = price.storeName.lowercase()
        if (name.contains("steam") || shopNameToStoreKey(name) != null) return@filter true
        // Keyshop genérica + DRM vazio + publisher conhecido → assume DRM do publisher.
        isShopAllowed(
            shopName = price.storeName,
            drmName = inferredDrm,
            disabledStores = disabledStores,
        )
    }
}

/**
 * Variante de [isShopAllowed] para quando apenas o nome da loja está disponível (sem DRM).
 * Usada no seletor de lojas em Settings e no filtro de lojas do Deal bottom-sheet.
 *
 * @param disabledStores Set de chaves de lojas **desativadas** pelo usuário.
 *   Set vazio = todas as lojas visíveis (comportamento padrão).
 */
fun isStoreNameAllowed(
    storeName: String,
    disabledStores: Set<String>,
): Boolean {
    val name = storeName.lowercase()
    if (name.contains("zoom")) return false
    val key = shopNameToStoreKey(name) ?: return true
    return key !in disabledStores
}

/**
 * Retorna `true` se este deal deve aparecer nos resultados com base nas preferências do usuário.
 *
 * Semântica opt-out: set vazio = todas as lojas visíveis. Adicionar uma chave ao set
 * remove deals daquela plataforma — seja pelo nome da loja ou pelo DRM declarado.
 *
 * O deal é bloqueado se **qualquer** das chaves abaixo estiver em [disabledStores]:
 * - A chave derivada de [shopName] (ex.: "Epic Games Store" → EPIC).
 * - A chave derivada de **cada token não-Steam** em [drmName] (ex.: "Steam, GOG Galaxy" → GOG).
 *
 * Cobre cenários como:
 * - Loja oficial (shop = "Epic Games Store", drm = "") → EPIC pela shop.
 * - Revenda de chave Epic em Humble (shop = "Humble Store", drm = "Epic Games") → EPIC pelo DRM.
 * - Chave dual-DRM (shop = "Humble", drm = "Steam, GOG Galaxy") → GOG pelo segundo token.
 * - "Zoom" é sempre excluído (não é plataforma de jogos).
 *
 * @param shopName     Nome da loja (comparado em lowercase).
 * @param drmName      DRM(s) declarado(s) para o deal — pode conter múltiplos separados por vírgula.
 * @param disabledStores Set de chaves de lojas **desativadas** pelo usuário.
 */
fun isShopAllowed(
    shopName: String,
    drmName: String = "",
    disabledStores: Set<String>,
): Boolean {
    val name = shopName.lowercase()
    if (name.contains("zoom")) return false

    // Atalho: nada desativado → permite tudo.
    if (disabledStores.isEmpty()) return true

    // Chave derivada do nome da loja.
    shopNameToStoreKey(name)?.let { if (it in disabledStores) return false }

    // Chaves derivadas de cada token de DRM (ITAD pode retornar "Steam, GOG Galaxy", etc.).
    drmName.split(',').forEach { raw ->
        val token = raw.trim().lowercase()
        if (token.isNotEmpty()) {
            drmTokenToStoreKey(token)?.let { if (it in disabledStores) return false }
        }
    }

    return true
}
