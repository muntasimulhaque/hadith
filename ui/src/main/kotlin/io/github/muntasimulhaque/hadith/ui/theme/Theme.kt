package io.github.muntasimulhaque.hadith.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

/**
 * The theme: the palette, and a Material scheme built from it so no component
 * draws a color of its own.
 *
 * Primary is the accent, the teal, and the ink is the surface's own text:
 * Material's roles say the accent is primary and the words are on surface,
 * and the app had them the other way round, which is what made near black
 * behave as a second accent (owner decision, 1.0; 0.6 mapped the ink to
 * primary). A filled accent carries the page's ground for its words, which is
 * the same pair TextButton uses.
 */
@Composable
fun HadithTheme(dark: Boolean, content: @Composable () -> Unit) {
    val palette = if (dark) DarkPalette else LightPalette
    val scheme = if (dark) {
        darkColorScheme(
            primary = palette.teal,
            onPrimary = palette.background,
            primaryContainer = palette.tealSelected,
            onPrimaryContainer = palette.teal,
            secondary = palette.teal,
            onSecondary = palette.background,
            secondaryContainer = palette.tealSelected,
            onSecondaryContainer = palette.teal,
            tertiary = palette.teal,
            onTertiary = palette.background,
            tertiaryContainer = palette.tealSelected,
            onTertiaryContainer = palette.teal,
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
            scrim = palette.scrim,
        )
    } else {
        lightColorScheme(
            primary = palette.teal,
            onPrimary = palette.background,
            primaryContainer = palette.tealSelected,
            onPrimaryContainer = palette.teal,
            secondary = palette.teal,
            onSecondary = palette.background,
            secondaryContainer = palette.tealSelected,
            onSecondaryContainer = palette.teal,
            tertiary = palette.teal,
            onTertiary = palette.background,
            tertiaryContainer = palette.tealSelected,
            onTertiaryContainer = palette.teal,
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
            scrim = palette.scrim,
        )
    }
    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
