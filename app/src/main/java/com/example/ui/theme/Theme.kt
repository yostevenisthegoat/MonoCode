package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

val LocalMonoPalette = staticCompositionLocalOf { MonoVoidPalette }

private val MonoShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp),
)

@Composable
fun MonoCodesTheme(
    palette: MonoPalette = MonoVoidPalette,
    content: @Composable () -> Unit,
) {
    val colorScheme = darkColorScheme(
        primary = palette.accentPrimary,
        onPrimary = palette.accentOnPrimary,
        primaryContainer = palette.elevatedSurface,
        onPrimaryContainer = palette.textPrimary,
        secondary = palette.textSecondary,
        onSecondary = palette.voidBackground,
        secondaryContainer = palette.highlightSurface,
        onSecondaryContainer = palette.textPrimary,
        tertiary = palette.diagnosticInfo,
        background = palette.voidBackground,
        onBackground = palette.textPrimary,
        surface = palette.panelSurface,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.elevatedSurface,
        onSurfaceVariant = palette.textSecondary,
        outline = palette.borderSubtle,
        outlineVariant = palette.borderStrong,
        error = palette.diagnosticError,
        onError = palette.voidBackground,
    )

    CompositionLocalProvider(LocalMonoPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MonoTypography,
            shapes = MonoShapes,
            content = content,
        )
    }
}
