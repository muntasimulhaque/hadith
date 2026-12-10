package io.github.muntasimulhaque.hadith.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * The colors one ground is drawn with. The theme owns them so a surface asks
 * the palette and never mixes its own (owner decision, 0.1).
 */
data class Palette(
    val background: Color,
    val surface: Color,
    val outline: Color,
    val ink: Color,
    val readingInk: Color,
    val muted: Color,
    val controlOutline: Color,
    val teal: Color,
    val tealSelected: Color,
    val tealFound: Color,
    val error: Color,
    val scrim: Color,
)

val LightPalette = Palette(
    background = PaperBackground,
    surface = PaperSurface,
    outline = PaperOutline,
    ink = PaperInk,
    readingInk = PaperReadingInk,
    muted = PaperMuted,
    controlOutline = ControlOutline,
    teal = PaperTeal,
    tealSelected = PaperTeal.over(PaperBackground, 0.08f),
    tealFound = PaperTeal.over(PaperBackground, 0.16f),
    error = PaperError,
    scrim = PaperInk.copy(alpha = 0.22f),
)

val DarkPalette = Palette(
    background = NightBackground,
    surface = NightSurface,
    outline = NightOutline,
    ink = NightInk,
    readingInk = NightReadingInk,
    muted = NightMuted,
    controlOutline = ControlOutline,
    teal = NightTeal,
    tealSelected = NightTeal.over(NightBackground, 0.14f),
    tealFound = NightTeal.over(NightBackground, 0.24f),
    error = NightError,
    scrim = Color.Black.copy(alpha = 0.45f),
)

val LocalPalette = staticCompositionLocalOf { LightPalette }
