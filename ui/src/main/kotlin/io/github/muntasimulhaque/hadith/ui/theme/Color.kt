package io.github.muntasimulhaque.hadith.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * The palette: two grounds, ink, and one color besides ink.
 *
 * The teal is verdigris, the oxidized copper the illuminators used for
 * headings and borders. It carries structure (a chapter's title, a hadith's
 * number, the chapter the reader stands in, the word a search found). It never
 * colors an action: every act wears ink, in a rounded shape, because a
 * colored button in a book of hadith reads as an instruction (owner decision, 0.6;
 * 0.1 used a red rubric). Contrast is measured by ContrastTest. The
 * sheet is paper, not a white card, and the light scrim is light enough that
 * the page stays a page (owner decision, 0.5; 0.6).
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
