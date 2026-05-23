package com.dealhunter.app.core.data.util

/** Chaves das lojas controladas pelo usuário em Configurações → Lojas e Plataformas. */
object ExcludedStoreKeys {
    const val EPIC = "epic"
    const val GOG = "gog"
    const val UBISOFT = "ubisoft"
    const val EA = "ea"
    const val BLIZZARD = "blizzard"
    const val MICROSOFT = "microsoft"

    /** Lista ordenada para exibição na UI. */
    val ALL: List<Pair<String, String>> = listOf(
        EPIC to "Epic Games Store",
        GOG to "GOG",
        UBISOFT to "Ubisoft Connect",
        EA to "EA App / Origin",
        BLIZZARD to "Battle.net",
        MICROSOFT to "Microsoft Store",
    )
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
    if (name.contains("epic")) return ExcludedStoreKeys.EPIC !in disabledStores
    if (name.contains("gog")) return ExcludedStoreKeys.GOG !in disabledStores
    if (name.contains("ubisoft") || name.contains("uplay")) return ExcludedStoreKeys.UBISOFT !in disabledStores
    if (name.contains("ea app") || name.contains("ea store") || name.contains("origin")) {
        return ExcludedStoreKeys.EA !in disabledStores
    }
    if (name.contains("blizzard") || name.contains("battle.net")) return ExcludedStoreKeys.BLIZZARD !in disabledStores
    if (name.contains("microsoft") || name.contains("xbox")) return ExcludedStoreKeys.MICROSOFT !in disabledStores
    return true
}

/**
 * Retorna `true` se esta loja deve aparecer nos resultados com base nas preferências do usuário.
 *
 * Semântica opt-out: set vazio = todas as lojas visíveis. Adicionar uma chave ao set
 * remove aquela plataforma dos resultados.
 *
 * Regras:
 * - "Zoom" é sempre excluído (não é plataforma de jogos).
 * - Lojas com DRM vazio ou Steam DRM → sempre permitidas (keyshops, GMG, Nuuvem, etc.).
 * - Loja Epic → bloqueada se `"epic" in disabledStores`.
 * - DRM não-Steam de plataforma conhecida → bloqueado se a chave estiver em `disabledStores`.
 * - DRM não-Steam de plataforma desconhecida (Humble, itch.io) → permitido por padrão.
 *
 * @param shopName     Nome da loja (comparado em lowercase).
 * @param drmName      Primeiro DRM declarado para o deal (string vazia = sem DRM).
 * @param disabledStores Set de chaves de lojas **desativadas** pelo usuário.
 */
fun isShopAllowed(
    shopName: String,
    drmName: String = "",
    disabledStores: Set<String>,
): Boolean {
    val name = shopName.lowercase()
    if (name.contains("zoom")) return false

    // Epic é identificada pelo nome da loja.
    if (name.contains("epic")) return ExcludedStoreKeys.EPIC !in disabledStores

    // Sem DRM ou DRM Steam → sempre permitido.
    val hasNonSteamDrm = drmName.isNotEmpty() && !drmName.contains("Steam", ignoreCase = true)
    if (!hasNonSteamDrm) return true

    // DRM não-Steam: critério primário = nome do DRM; fallback = nome da loja.
    val drm = drmName.lowercase()

    if (drm.contains("gog") || drm.contains("galaxy") || name.contains("gog")) {
        return ExcludedStoreKeys.GOG !in disabledStores
    }

    if (drm.contains("ubisoft") || drm.contains("uplay") || name.contains("ubisoft")) {
        return ExcludedStoreKeys.UBISOFT !in disabledStores
    }

    if (drm.contains("ea") ||
        drm.contains("origin") ||
        name.contains("ea app") ||
        name.contains("ea store") ||
        name.contains("origin")
    ) {
        return ExcludedStoreKeys.EA !in disabledStores
    }

    if (drm.contains("blizzard") || drm.contains("battle") || name.contains("blizzard")) {
        return ExcludedStoreKeys.BLIZZARD !in disabledStores
    }

    if (drm.contains("xbox") || drm.contains("microsoft") || name.contains("microsoft")) {
        return ExcludedStoreKeys.MICROSOFT !in disabledStores
    }

    // DRM de plataforma desconhecida (Humble, itch.io, etc.) → permitido por padrão.
    return true
}
