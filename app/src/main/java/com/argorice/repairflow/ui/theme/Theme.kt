package com.argorice.repairflow.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object Rf {
    val colors: RfColors
        @Composable
        @ReadOnlyComposable
        get() = LocalRfColors.current
}

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** Material components read the scheme; custom ones read [Rf.colors]. Both come from the same tokens. */
private fun schemeFor(c: RfColors): ColorScheme {
    return if (c.isDark) {
        darkColorScheme(
            primary = c.accent, onPrimary = c.onAccent, primaryContainer = c.accentSoft, onPrimaryContainer = c.accentInk,
            secondary = c.accent, onSecondary = c.onAccent, secondaryContainer = c.accentSoft, onSecondaryContainer = c.accentInk,
            tertiary = c.success.solid, onTertiary = Color.White,
            background = c.canvas, onBackground = c.ink, surface = c.surface, onSurface = c.ink,
            surfaceVariant = c.surface2, onSurfaceVariant = c.ink2, surfaceTint = Color.Transparent,
            inverseSurface = c.ink, inverseOnSurface = c.surface, inversePrimary = c.accentInk,
            error = c.danger.solid, onError = Color.White, errorContainer = c.danger.soft, onErrorContainer = c.danger.ink,
            outline = c.lineStrong, outlineVariant = c.line, scrim = Color.Black,
            surfaceBright = c.surface2, surfaceDim = c.canvas,
            surfaceContainerLowest = c.canvas, surfaceContainerLow = c.surface, surfaceContainer = c.surface,
            surfaceContainerHigh = c.surface2, surfaceContainerHighest = c.surface3,
        )
    } else {
        lightColorScheme(
            primary = c.accent, onPrimary = c.onAccent, primaryContainer = c.accentSoft, onPrimaryContainer = c.accentInk,
            secondary = c.accent, onSecondary = c.onAccent, secondaryContainer = c.accentSoft, onSecondaryContainer = c.accentInk,
            tertiary = c.success.solid, onTertiary = Color.White,
            background = c.canvas, onBackground = c.ink, surface = c.surface, onSurface = c.ink,
            surfaceVariant = c.surface2, onSurfaceVariant = c.ink2, surfaceTint = Color.Transparent,
            inverseSurface = c.ink, inverseOnSurface = c.surface, inversePrimary = c.accentLine,
            error = c.danger.solid, onError = Color.White, errorContainer = c.danger.soft, onErrorContainer = c.danger.ink,
            outline = c.lineStrong, outlineVariant = c.line, scrim = Color.Black,
            surfaceBright = c.surface, surfaceDim = c.surface3,
            surfaceContainerLowest = c.surface, surfaceContainerLow = c.surface, surfaceContainer = c.surface,
            surfaceContainerHigh = c.surface, surfaceContainerHighest = c.surface2,
        )
    }
}

@Composable
fun RepairFlowTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors = if (dark) DarkColors else LightColors
    CompositionLocalProvider(LocalRfColors provides colors) {
        MaterialTheme(
            colorScheme = schemeFor(colors),
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
