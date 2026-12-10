package io.github.muntasimulhaque.hadith.ui.theme

import androidx.compose.ui.unit.dp

/**
 * The app's one measure. Every margin, gap, and corner comes from here.
 *
 * The reading is a page, not a bar: a toolbar at the top, the text, a turn at
 * the foot, and no rule between them. Nothing floats over the text, and a rule
 * is never drawn to separate two things that space can separate (owner
 * decision, 0.7; 0.6). The page's own vertical rhythm is measured in em, beside
 * the type that sets it.
 */
object Space {
    val page = 24.dp
    val sheetCorner = 28.dp
    val buttonCorner = 20.dp
    /** The 48 dp touch target every word that acts gets (owner decision, 0.4). */
    val buttonHeight = 48.dp
    val buttonPadding = 16.dp
    val icon = 48.dp
    val glyph = 24.dp
    val stroke = 1.75.dp
    /** The page's toolbar: Contents, Search, Save, Share, Settings. */
    val toolbar = 48.dp
    /** The page's turn: previous and next, at the corners. */
    val turn = 56.dp
    val sheetHeader = 56.dp
    /**
     * The absolute widest line of the reading. The reading also caps itself at
     * about 34 em, so the small steps do not run ninety characters on a
     * tablet (owner decision, 0.3; 0.4; 0.5).
     */
    val measure = 640.dp
}
