package io.github.muntasimulhaque.hadith.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

/**
 * The theme: the palette, and a Material scheme built from it so no component
 * draws a color of its own. Primary is the ink (every act), secondary and
 * tertiary the rubric (structure), and the containers the page and the sheet.
 */
@Composable
fun HadithTheme(dark: Boolean, content: @Composable () -> Unit) {
    val palette = if (dark) DarkPalette else LightPalette
    val scheme = if (dark) {
        darkColorScheme(
            primary = palette.ink,
            onPrimary = palette.background,
            primaryContainer = palette.surface,
            onPrimaryContainer = palette.ink,
            secondary = palette.rubric,
            onSecondary = palette.background,
            secondaryContainer = palette.rubricSelected,
            onSecondaryContainer = palette.ink,
            tertiary = palette.rubric,
            onTertiary = palette.background,
            tertiaryContainer = palette.rubricSelected,
            onTertiaryContainer = palette.ink,
            error = palette.error,
            onError = palette.background,
            errorContainer = palette.error,
            onErrorContainer = palette.background,
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.background,
            onSurfaceVariant = palette.muted,
            surfaceContainerLowest = palette.background,
            surfaceContainerLow = palette.background,
            surfaceContainer = palette.surface,
            surfaceContainerHigh = palette.surface,
            surfaceContainerHighest = palette.surface,
            outline = palette.outline,
            outlineVariant = palette.outline,
            scrim = Color.Black,
        )
    } else {
        lightColorScheme(
            primary = palette.ink,
            onPrimary = palette.surface,
            primaryContainer = palette.surface,
            onPrimaryContainer = palette.ink,
            secondary = palette.rubric,
            onSecondary = palette.surface,
            secondaryContainer = palette.rubricSelected,
            onSecondaryContainer = palette.ink,
            tertiary = palette.rubric,
            onTertiary = palette.surface,
            tertiaryContainer = palette.rubricSelected,
            onTertiaryContainer = palette.ink,
            error = palette.error,
            onError = palette.surface,
            errorContainer = palette.error,
            onErrorContainer = palette.surface,
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.background,
            onSurfaceVariant = palette.muted,
            surfaceContainerLowest = palette.background,
            surfaceContainerLow = palette.background,
            surfaceContainer = palette.surface,
            surfaceContainerHigh = palette.surface,
            surfaceContainerHighest = palette.surface,
            outline = palette.outline,
            outlineVariant = palette.outline,
            scrim = Color.Black,
        )
    }
    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
