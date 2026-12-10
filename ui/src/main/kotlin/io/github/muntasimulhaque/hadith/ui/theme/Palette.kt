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
    val rubric: Color,
    val rubricSelected: Color,
    val rubricFound: Color,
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
    rubric = PaperRubric,
    rubricSelected = PaperRubric.over(PaperBackground, 0.12f),
    rubricFound = PaperRubric.over(PaperBackground, 0.22f),
    error = PaperError,
    scrim = PaperInk.copy(alpha = 0.32f),
)

val DarkPalette = Palette(
    background = NightBackground,
    surface = NightSurface,
    outline = NightOutline,
    ink = NightInk,
    readingInk = NightReadingInk,
    muted = NightMuted,
    controlOutline = ControlOutline,
    rubric = NightRubric,
    rubricSelected = NightRubric.over(NightBackground, 0.18f),
    rubricFound = NightRubric.over(NightBackground, 0.28f),
    error = NightError,
    scrim = Color.Black.copy(alpha = 0.55f),
)

val LocalPalette = staticCompositionLocalOf { LightPalette }
