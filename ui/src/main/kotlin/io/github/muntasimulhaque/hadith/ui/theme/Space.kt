package io.github.muntasimulhaque.hadith.ui.theme

import androidx.compose.ui.unit.dp

/**
 * The app's one measure. Every margin, gap, and corner comes from here.
 *
 * The reading is a page, not a bar: the running head is a thin line at the
 * top, the pill is a guest at the foot, and the page keeps the room between
 * them (owner decision, 0.5).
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
    val hairline = 1.dp
    /** The running head: the collection and the book, while chrome is shown. */
    val runningHead = 24.dp
    /** The paper fade under the status bar when the chrome is away. */
    val topFade = 40.dp
    /** The reading pill at the foot: Contents, Search, and the text settings. */
    val pill = 56.dp
    val pillLift = 12.dp
    /** The always-on progress line at the very foot of the page. */
    val progress = 2.dp
    /** The strip a hadith raises: its reference, its grade, and its three acts. */
    val actions = 56.dp
    /** Kept for the old measure, in case a surface still names the bar. */
    val bar = 56.dp
    val rowTop = 28.dp
    val arabicToEnglish = 20.dp
    val englishToFoot = 10.dp
    val rowBottom = 28.dp
    val chapterTop = 28.dp
    val chapterGap = 8.dp
    val chapterToHadith = 10.dp
    /**
     * The absolute widest line of the reading. The reading also caps itself at
     * about 34 em, so the small steps do not run ninety characters on a
     * tablet (owner decision, 0.3; 0.4; 0.5).
     */
    val measure = 640.dp
    /** The breath between two paragraphs of one narration. */
    val paragraph = 10.dp
    val bookTop = 32.dp
    val bookToChapter = 16.dp
}
