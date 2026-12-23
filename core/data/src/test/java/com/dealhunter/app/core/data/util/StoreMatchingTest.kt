package com.dealhunter.app.core.data.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Casamento de nomes de loja e de DRM com as chaves de Configurações → Lojas e Plataformas. */
class StoreMatchingTest {
    private fun bloqueadaPorDrm(
        drm: String,
        chave: String,
    ) = !isShopAllowed(shopName = "Humble Store", drmName = drm, disabledStores = setOf(chave))

    private fun bloqueadaPorLoja(
        loja: String,
        chave: String,
    ) = !isShopAllowed(shopName = loja, disabledStores = setOf(chave))

    @Test
    fun `DRMs conhecidos continuam sendo bloqueados pela chave certa`() {
        assertTrue(bloqueadaPorDrm("EA app", ExcludedStoreKeys.EA))
        assertTrue(bloqueadaPorDrm("Origin", ExcludedStoreKeys.EA))
        assertTrue(bloqueadaPorDrm("Epic Games Store", ExcludedStoreKeys.EPIC))
        assertTrue(bloqueadaPorDrm("GOG Galaxy", ExcludedStoreKeys.GOG))
        assertTrue(bloqueadaPorDrm("Steam, GOG Galaxy", ExcludedStoreKeys.GOG))
        assertTrue(bloqueadaPorDrm("Ubisoft Connect", ExcludedStoreKeys.UBISOFT))
        assertTrue(bloqueadaPorDrm("Uplay", ExcludedStoreKeys.UBISOFT))
        assertTrue(bloqueadaPorDrm("Battle.net", ExcludedStoreKeys.BLIZZARD))
        assertTrue(bloqueadaPorDrm("Xbox", ExcludedStoreKeys.MICROSOFT))
        assertTrue(bloqueadaPorDrm("Microsoft Store", ExcludedStoreKeys.MICROSOFT))
        assertTrue(bloqueadaPorDrm("Rockstar Games Launcher", ExcludedStoreKeys.ROCKSTAR))
        assertTrue(bloqueadaPorDrm("DRM Free", ExcludedStoreKeys.DRM_FREE))
        assertTrue(bloqueadaPorDrm("DRM-Free", ExcludedStoreKeys.DRM_FREE))
    }

    @Test
    fun `lojas conhecidas continuam sendo bloqueadas pela chave certa`() {
        assertTrue(bloqueadaPorLoja("Epic Games Store", ExcludedStoreKeys.EPIC))
        assertTrue(bloqueadaPorLoja("GOG.com", ExcludedStoreKeys.GOG))
        assertTrue(bloqueadaPorLoja("EA app", ExcludedStoreKeys.EA))
        assertTrue(bloqueadaPorLoja("Origin", ExcludedStoreKeys.EA))
        assertTrue(bloqueadaPorLoja("Ubisoft Store", ExcludedStoreKeys.UBISOFT))
        assertTrue(bloqueadaPorLoja("Battle.net", ExcludedStoreKeys.BLIZZARD))
        assertTrue(bloqueadaPorLoja("Microsoft Store", ExcludedStoreKeys.MICROSOFT))
        assertTrue(bloqueadaPorLoja("Rockstar Games Store", ExcludedStoreKeys.ROCKSTAR))
        assertTrue(bloqueadaPorLoja("Social Club", ExcludedStoreKeys.ROCKSTAR))
    }

    @Test
    fun `DRM que apenas contem as letras ea nao e tratado como EA`() {
        assertFalse(bloqueadaPorDrm("Beamdog Client", ExcludedStoreKeys.EA))
        assertFalse(bloqueadaPorDrm("Headup Launcher", ExcludedStoreKeys.EA))
    }

    @Test
    fun `DRM Battlestate nao e tratado como Battle net`() {
        assertFalse(bloqueadaPorDrm("Battlestate Games Launcher", ExcludedStoreKeys.BLIZZARD))
    }

    @Test
    fun `loja cujo nome so comeca com origin nao e tratada como EA`() {
        assertFalse(bloqueadaPorLoja("Original Games Store", ExcludedStoreKeys.EA))
    }

    @Test
    fun `isStoreNameAllowed segue a mesma regra de token inteiro`() {
        assertFalse(isStoreNameAllowed("Origin", setOf(ExcludedStoreKeys.EA)))
        assertTrue(isStoreNameAllowed("Original Games Store", setOf(ExcludedStoreKeys.EA)))
    }
}
