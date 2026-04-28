package com.dealhunter.app.core.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.lightColorScheme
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

private val LightColorScheme =
    lightColorScheme(
        primary = PrimaryDim,
        onPrimary = Color.White,
        secondary = Secondary,
        onSecondary = Color.White,
        background = Color(0xFFF5F6FA),
        onBackground = Color(0xFF080B14),
        surface = Color.White,
        onSurface = Color(0xFF1A2035),
        error = Error,
    )

@Composable
fun DealHunterTheme(
    darkTheme: Boolean = true,
    dynamicColors: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme =
        when {
            dynamicColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
                dynamicDarkColorScheme(LocalContext.current)
            darkTheme -> DarkColorScheme
            else -> LightColorScheme
        }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = DealHunterTypography,
        shapes = DealHunterShapes,
        content = content,
    )
}
