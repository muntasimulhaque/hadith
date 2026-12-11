package io.github.muntasimulhaque.hadith.ui.theme

import androidx.compose.ui.unit.dp

/**
 * The app's one measure. Every margin, gap, and corner comes from here.
 *
 * The reading is a page: one bar at the foot, the text, and no second bar at
 * the head. Nothing floats over the text, and a rule is never drawn to
 * separate two things that space can separate (owner decision, 0.9; 0.8;
 * 0.7; 0.6). The page's own vertical rhythm is measured in em, beside the type
 * that sets it.
 */
object Space {
    /** The reading page's side margin, and the measure of a comfortable line. */
    val page = 20.dp
    /** A sheet's side gutter: closer to the edge than the page, for a list to breathe. */
    val sheet = 16.dp
    val sheetCorner = 28.dp
    /** A card's corner: the reading preview, the share preview, a failed card. */
    val cardCorner = 16.dp
    val buttonCorner = 20.dp
    /** A small control's corner: a theme swatch, a text-size segment, an hour. */
    val controlCorner = 12.dp
    /** The wash behind a found word: a highlighter's corner, not a control's. */
    val washCorner = 4.dp
    /** The visual height of a text button; its 48 dp target comes from Material (owner decision, 0.4; 0.8). */
    val button = 40.dp
    val buttonPadding = 12.dp
    val icon = 48.dp
    val glyph = 24.dp
    val stroke = 1.75.dp
    /**
     * The air between two rows of one list. A place, a result, or a book is a
     * row with its own air on both sides, so two of them never read as one
     * paragraph: the lists carry this gap and the rows carry one padding, and
     * no list invents its own number (owner decision, 1.0).
     */
    val listGap = 12.dp
    /** The page's bar: the turn's two arrows and the five acts, in one row. */
    val toolbar = 48.dp
    /**
     * The app's one column: the reading and a sheet's content. The reading
     * once capped itself at about 34 em; the cap is the column now, so the
     * page and the sheet share one measure and the reader's own step does not
     * narrow the page on a wide window (owner decision, 0.9; 0.5; 0.8).
     */
    val measure = 640.dp
}
