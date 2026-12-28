package com.dealhunter.app.core.ui.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UriUtilTest {
    @Test
    fun `links https e http sao aceitos`() {
        assertTrue(isSafeWebUrl("https://store.steampowered.com/app/730"))
        assertTrue(isSafeWebUrl("  HTTPS://gg.deals/game/x "))
        assertTrue(isSafeWebUrl("http://exemplo.test/a"))
    }

    @Test
    fun `esquemas perigosos e entradas vazias sao recusados`() {
        listOf(
            "javascript:alert(1)",
            "intent://scan/#Intent;scheme=zxing;end",
            "file:///sdcard/x",
            "content://com.dealhunter.app.fileprovider/x",
            "market://details?id=a",
            "tel:123",
            "https://",
            "",
            "   ",
            "store.steampowered.com",
        ).forEach { assertFalse("deveria recusar: $it", isSafeWebUrl(it)) }
        assertFalse(isSafeWebUrl(null))
    }
}
