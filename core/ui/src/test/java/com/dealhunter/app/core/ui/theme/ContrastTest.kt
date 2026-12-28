package com.dealhunter.app.core.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

/** Contraste WCAG 2.x dos tokens do tema escuro (AA para texto normal = 4,5:1). */
class ContrastTest {
    private fun canal(c: Float): Double = if (c <= 0.03928f) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)

    private fun luminancia(c: Color): Double = 0.2126 * canal(c.red) + 0.7152 * canal(c.green) + 0.0722 * canal(c.blue)

    private fun contraste(
        frente: Color,
        fundo: Color,
    ): Double {
        val a = luminancia(frente.compositeOver(fundo))
        val b = luminancia(fundo)
        return (maxOf(a, b) + 0.05) / (minOf(a, b) + 0.05)
    }

    private fun exige(
        nome: String,
        frente: Color,
        fundo: Color,
        minimo: Double = 4.5,
    ) {
        val c = contraste(frente, fundo)
        assertTrue("$nome: contraste %.2f abaixo de %.1f".format(c, minimo), c >= minimo)
    }

    @Test
    fun `textos principais passam em AA nos fundos do tema`() {
        for (fundo in listOf(Background, Surface, SurfaceVariant, SurfaceContainer)) {
            exige("OnBackground", OnBackground, fundo)
            exige("OnSurface", OnSurface, fundo)
            exige("OnSurfaceVariant", OnSurfaceVariant, fundo)
            exige("Primary", Primary, fundo)
        }
    }

    @Test
    fun `texto secundario com transparencia minima ainda passa em AA`() {
        // Regra do projeto: Text com copy(alpha) nunca abaixo destes valores.
        exige("onBackground a ${MIN_ALPHA_ON_BACKGROUND}", OnBackground.copy(alpha = MIN_ALPHA_ON_BACKGROUND), Background)
        exige("onSurface a ${MIN_ALPHA_ON_SURFACE}", OnSurface.copy(alpha = MIN_ALPHA_ON_SURFACE), Surface)
    }

    @Test
    fun `selos e erro passam em AA sobre o fundo`() {
        exige("Error", Error, Background)
        exige("BadgeATL", BadgeATL, Background)
        exige("BadgeFree", BadgeFree, Background)
        exige("BadgeHot", BadgeHot, Background)
    }

    private companion object {
        const val MIN_ALPHA_ON_BACKGROUND = 0.55f
        const val MIN_ALPHA_ON_SURFACE = 0.6f
    }
}
