package io.github.muntasimulhaque.hadith.ui.theme

import androidx.compose.ui.unit.dp

/** The app's one measure. Every margin, gap, and corner comes from here. */
object Space {
    val page = 20.dp
    val sheetCorner = 28.dp
    val buttonCorner = 20.dp
    /** The 48 dp touch target every word that acts gets (owner decision, 0.4). */
    val buttonHeight = 48.dp
    val buttonPadding = 16.dp
    val icon = 48.dp
    val glyph = 24.dp
    val stroke = 1.75.dp
    val hairline = 1.dp
    val bar = 56.dp
    val rowTop = 20.dp
    val arabicToEnglish = 16.dp
    val englishToFoot = 8.dp
    val rowBottom = 24.dp
    val chapterTop = 32.dp
    val chapterGap = 6.dp
    val chapterToHadith = 12.dp
    /**
     * The absolute widest line of the reading. The reading also caps itself at
     * about 34 em, so the small steps do not run ninety characters on a
     * tablet (owner decision, 0.3; 0.4).
     */
    val measure = 640.dp
    /** The breath between two paragraphs of one narration. */
    val paragraph = 6.dp
    val bookTop = 40.dp
    val bookToChapter = 20.dp
}
