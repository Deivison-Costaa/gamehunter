package com.dealhunter.app.core.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
    darkColorScheme(
        primary = Primary,
        onPrimary = OnPrimary,
        primaryContainer = PrimaryDim,
        onPrimaryContainer = OnPrimary,
        secondary = Secondary,
        onSecondary = OnSecondary,
        secondaryContainer = SecondaryDim,
        onSecondaryContainer = OnSecondary,
        tertiary = Tertiary,
        onTertiary = OnTertiary,
        background = Background,
        onBackground = OnBackground,
        surface = Surface,
        onSurface = OnSurface,
        surfaceVariant = SurfaceVariant,
        onSurfaceVariant = OnSurfaceVariant,
        outline = Outline,
        outlineVariant = OutlineVariant,
        error = Error,
        onError = OnError,
        scrim = Color(0xFF000000),
    )

/**
 * O app é escuro por design (fundo `#080B14`): não há tema claro. As cores dinâmicas (Material You)
 * trocam só o destaque (primary, secondary, tertiary e seus containers) e mantêm fundos, superfícies e
 * textos da marca, que foram verificados para contraste AA. Com o esquema dinâmico inteiro, o fundo
 * mudava com o papel de parede e o contraste dos textos fixos deixava de valer.
 */
@Composable
fun DealHunterTheme(
    dynamicColors: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme =
        if (dynamicColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val dynamic = dynamicDarkColorScheme(LocalContext.current)
            DarkColorScheme.copy(
                primary = dynamic.primary,
                onPrimary = dynamic.onPrimary,
                primaryContainer = dynamic.primaryContainer,
                onPrimaryContainer = dynamic.onPrimaryContainer,
                secondary = dynamic.secondary,
                onSecondary = dynamic.onSecondary,
                secondaryContainer = dynamic.secondaryContainer,
                onSecondaryContainer = dynamic.onSecondaryContainer,
                tertiary = dynamic.tertiary,
                onTertiary = dynamic.onTertiary,
            )
        } else {
            DarkColorScheme
        }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = DealHunterTypography,
        shapes = DealHunterShapes,
        content = content,
    )
}
