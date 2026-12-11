package io.github.muntasimulhaque.hadith.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * The palette: two grounds, ink, and one color besides ink.
 *
 * The teal is verdigris, the oxidized copper the illuminators used for
 * headings and borders. It carries structure (a chapter's title, a hadith's
 * number, the chapter the reader stands in, the word a search found) and the
 * state of a control: the chosen word in Contents and Search, the chosen
 * segment of the size row, the chosen hour, the theme's own ring, the switch
 * that is on, the bookmark that is saved, and the one filled act of a sheet.
 * The ink is type, and a solid ink field is gone from the app: two accents
 * were one too many, and a block of near black is loud on a page of paper
 * (owner decision, 1.0; 0.6, which gave every act the ink, is the road not
 * taken). A teal field is read with the page's own ground, never with ink:
 * paper on verdigris measures 7.02 to 1 and the night's ground on the night's
 * teal 9.41 to 1, so the accent is never a low-contrast fill, and a chosen
 * word on its own 8 percent wash still measures 6.2 to 1. Contrast is
 * measured by ContrastTest. The sheet is paper, not a white card, and the
 * light scrim is light enough that the page stays a page (owner decision, 0.5;
 * 0.6).
 */

val PaperBackground = Color(0xFFF6F1E6)
val PaperSurface = Color(0xFFFBF7EE)
val PaperOutline = Color(0xFFE4DAC9)
val PaperInk = Color(0xFF211E19)
val PaperReadingInk = Color(0xFF2A2620)
val PaperMuted = Color(0xFF5F5A50)
val PaperTeal = Color(0xFF1F5A56)

val NightBackground = Color(0xFF1C1A18)
val NightSurface = Color(0xFF242220)
val NightOutline = Color(0xFF3A352F)
val NightInk = Color(0xFFE5E2DB)
val NightReadingInk = Color(0xFFD8D4CC)
val NightMuted = Color(0xFFC1BCB2)
val NightTeal = Color(0xFF93C9C3)
val NightError = Color(0xFFE6B8CB)

/** The boundary of a control, strong enough to clear 3 to 1 on both grounds. */
val ControlOutline = Color(0xFF8A8275)
val PaperError = Color(0xFF5C2A45)

/** The teal laid over a ground at [alpha], opaque, so no text sits on a wash. */
fun Color.over(ground: Color, alpha: Float): Color = Color(
    red = red * alpha + ground.red * (1 - alpha),
    green = green * alpha + ground.green * (1 - alpha),
    blue = blue * alpha + ground.blue * (1 - alpha),
    alpha = 1f,
)
