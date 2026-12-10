package io.github.muntasimulhaque.hadith.ui.theme

import androidx.compose.ui.unit.dp

/**
 * The app's one measure. Every margin, gap, and corner comes from here.
 *
 * The reading is a page, not a bar: a quiet head, the text, a folio, and a
 * fixed foot. Nothing floats over the text, and a rule is never drawn to
 * separate two things that space can separate (owner decision, 0.6).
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
    /** The page's head: the collection and the book, and the two page controls. */
    val head = 48.dp
    /** The page's foot: Contents, Search, Save, Share, and the text settings. */
    val foot = 56.dp
    /** The hadith's number at the foot of the page. */
    val folio = 20.dp
    val sheetHeader = 56.dp
    val rowTop = 24.dp
    val rowBottom = 24.dp
    val chapterTop = 24.dp
    val chapterGap = 8.dp
    val chapterToHadith = 12.dp
    /**
     * The absolute widest line of the reading. The reading also caps itself at
     * about 34 em, so the small steps do not run ninety characters on a
     * tablet (owner decision, 0.3; 0.4; 0.5).
     */
    val measure = 640.dp
    val bookTop = 32.dp
    val bookToChapter = 16.dp
}
