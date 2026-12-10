package io.github.muntasimulhaque.hadith.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * The palette: two grounds, ink, and one color besides ink.
 *
 * The rubric is the vermilion the manuscripts wrote their headings in. It
 * carries structure (a chapter's titles, a hadith's number, the chapter the
 * reader stands in) and the word a search found. It never colors an action:
 * every act wears ink, in a rounded shape, because a red button in a book of
 * hadith reads as a warning (owner decision, 0.1). Contrast is measured by
 * ContrastTest (owner decision, 0.3).
 */

val PaperBackground = Color(0xFFFBF9F4)
val PaperSurface = Color(0xFFFFFFFF)
val PaperOutline = Color(0xFFE7E4E0)
val PaperInk = Color(0xFF292622)
val PaperReadingInk = Color(0xFF363330)
val PaperMuted = Color(0xFF5D5A55)
val PaperRubric = Color(0xFFA63A22)

val NightBackground = Color(0xFF1C1A18)
val NightSurface = Color(0xFF242220)
val NightOutline = Color(0xFF37332E)
val NightInk = Color(0xFFE5E2DB)
val NightReadingInk = Color(0xFFDAD7D0)
val NightMuted = Color(0xFFC1BCB2)
val NightRubric = Color(0xFFE28B73)
val NightError = Color(0xFFE6B8CB)

/** The boundary of a control, strong enough to clear 3 to 1 on both grounds. */
val ControlOutline = Color(0xFF8A857E)
val PaperError = Color(0xFF5C2A45)

/** The rubric laid over a ground at [alpha], opaque, so no text sits on a wash. */
fun Color.over(ground: Color, alpha: Float): Color = Color(
    red = red * alpha + ground.red * (1 - alpha),
    green = green * alpha + ground.green * (1 - alpha),
    blue = blue * alpha + ground.blue * (1 - alpha),
    alpha = 1f,
)
