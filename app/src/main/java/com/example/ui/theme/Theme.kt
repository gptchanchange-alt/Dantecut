package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DanteDarkColorScheme = darkColorScheme(
    primary = DanteAccent,
    onPrimary = DanteAccentText,
    primaryContainer = DanteHeroBg,
    onPrimaryContainer = DanteAccentSoft,
    secondary = DanteAccentSoft,
    onSecondary = DanteAccentText,
    secondaryContainer = DantePanelAlt,
    onSecondaryContainer = DanteText,
    tertiary = ClipOverlay,
    onTertiary = DanteText,
    background = DanteBg,
    onBackground = DanteText,
    surface = DantePanel,
    onSurface = DanteText,
    surfaceVariant = DantePanelAlt,
    onSurfaceVariant = DanteMuted,
    outline = DanteLine,
    outlineVariant = DanteHeroBorder,
    error = DanteDanger,
    onError = DanteAccentText,
)

private val DanteShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun DanteCutTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DanteDarkColorScheme,
        typography = DanteTypography,
        shapes = DanteShapes,
        content = content,
    )
}
