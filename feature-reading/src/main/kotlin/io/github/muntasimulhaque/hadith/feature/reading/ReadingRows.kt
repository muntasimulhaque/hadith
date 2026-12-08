package io.github.muntasimulhaque.hadith.feature.reading

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import io.github.muntasimulhaque.hadith.core.Chapter
import io.github.muntasimulhaque.hadith.core.ReadingItem
import io.github.muntasimulhaque.hadith.ui.glyph.Glyph
import io.github.muntasimulhaque.hadith.ui.glyph.GlyphIcon
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.Space
import io.github.muntasimulhaque.hadith.ui.theme.chapterArabic
import io.github.muntasimulhaque.hadith.ui.theme.chapterEnglish
import io.github.muntasimulhaque.hadith.ui.theme.readingArabic
import io.github.muntasimulhaque.hadith.ui.theme.readingEnglish
import io.github.muntasimulhaque.hadith.ui.theme.uiNumber
import io.github.muntasimulhaque.hadith.ui.theme.uiTitle

/** A chapter's head: the author's Arabic title over its English one, in the rubric. */
@Composable
fun ChapterHeader(chapter: Chapter, step: Int, bangla: Boolean) {
    val palette = LocalPalette.current
    Column2(
        Modifier
            .fillMaxWidth()
            .padding(top = Space.chapterTop, bottom = Space.chapterToHadith)
            .semantics(mergeDescendants = false) { heading() },
    ) {
        if (chapter.titleAr.isNotBlank()) {
            Text(
                chapter.titleAr,
                style = chapterArabic(step).copy(textDirection = TextDirection.Rtl),
                color = palette.rubric,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (chapter.titleEn.isNotBlank() && !bangla) {
            Text(
                chapter.titleEn,
                style = chapterEnglish(step),
                color = palette.rubric,
                modifier = Modifier.fillMaxWidth().padding(top = Space.chapterGap),
            )
        } else if (chapter.titleEn.isNotBlank() && bangla) {
            Text(
                chapter.titleEn,
                style = chapterEnglish(step, bangla = true),
                color = palette.rubric,
                modifier = Modifier.fillMaxWidth().padding(top = Space.chapterGap),
            )
        }
    }
}

/** A narration: its Arabic, its translation, and its grade and number at the foot. */
@Composable
fun HadithRow(
    entry: ReadingItem.Entry,
    translation: Boolean,
    bangla: Boolean,
    step: Int,
    saved: Boolean,
    onClick: () -> Unit,
    gradeSahih: String = "Sahih",
    cardActions: String = "Hadith",
) {
    val palette = LocalPalette.current
    val hadith = entry.hadith
    val reference = hadith.reference.toString()
    Column2(
        Modifier
            .fillMaxWidth()
            .clickable(
                onClickLabel = cardActions,
                onClick = onClick,
            )
            .padding(top = Space.rowTop, bottom = Space.rowBottom),
    ) {
        Text(
            hadith.arabic,
            style = readingArabic(step).copy(textDirection = TextDirection.Rtl),
            color = palette.readingInk,
            modifier = Modifier.fillMaxWidth(),
        )
        if (translation && hadith.english.isNotBlank()) {
            Text(
                io.github.muntasimulhaque.hadith.ui.kit.withProphetsMark(hadith.english),
                style = readingEnglish(step, bangla = bangla),
                color = palette.readingInk,
                modifier = Modifier.fillMaxWidth().padding(top = Space.arabicToEnglish),
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(top = Space.englishToFoot),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.weight(1f))
            val grade = hadith.gradeEn ?: gradeSahih
            Text(grade, style = uiNumber(), color = palette.muted)
            Text("  ·  ", style = uiNumber(), color = palette.muted)
            if (saved) {
                GlyphIcon(Glyph.Bookmark, palette.rubric, filled = true, size = 14)
                Spacer(Modifier.width(4.dp))
            }
            Text(
                hadith.reference.number,
                style = uiNumber(),
                color = palette.rubric,
                textAlign = TextAlign.End,
            )
        }
    }
}

/** A short column, so the two files share one shape without a layout import. */
@Composable
private fun Column2(modifier: Modifier, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    androidx.compose.foundation.layout.Column(modifier = modifier, content = content)
}
