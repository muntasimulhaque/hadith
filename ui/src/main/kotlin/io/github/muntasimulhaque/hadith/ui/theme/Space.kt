package io.github.muntasimulhaque.hadith.ui.theme

import androidx.compose.ui.unit.dp

/**
 * The app's one measure. Every margin, gap, and corner comes from here.
 *
 * The reading is a page, not a bar: one bar at the top, the text, and no
 * second bar at the foot. Nothing floats over the text, and a rule is never
 * drawn to separate two things that space can separate (owner decision, 0.8;
 * 0.7; 0.6). The page's own vertical rhythm is measured in em, beside the type
 * that sets it.
 */
object Space {
    /** The reading page's side margin, and the measure of a comfortable line. */
    val page = 24.dp
    /** A sheet's side gutter: closer to the edge than the page, for a list to breathe. */
    val sheet = 16.dp
    val sheetCorner = 28.dp
    val buttonCorner = 20.dp
    /** The visual height of a text button; its 48 dp target comes from Material (owner decision, 0.4; 0.8). */
    val button = 40.dp
    val buttonPadding = 16.dp
    val icon = 48.dp
    val glyph = 24.dp
    val stroke = 1.75.dp
    /** The page's bar: the turn's two arrows and the five acts, in one row. */
    val toolbar = 48.dp
    val sheetHeader = 56.dp
    /**
     * The absolute widest line of the reading. The reading also caps itself at
     * about 34 em, so the small steps do not run ninety characters on a
     * tablet (owner decision, 0.3; 0.4; 0.5). A sheet's content shares the cap,
     * so a wide window does not turn a list into a wall (owner decision, 0.8).
     */
    val measure = 640.dp
}
