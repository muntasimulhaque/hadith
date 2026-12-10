package io.github.muntasimulhaque.hadith.feature.reading

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import io.github.muntasimulhaque.hadith.core.Book
import io.github.muntasimulhaque.hadith.core.Chapter
import io.github.muntasimulhaque.hadith.core.ReadingItem
import io.github.muntasimulhaque.hadith.core.bareArabic
import io.github.muntasimulhaque.hadith.core.bareEnglish
import io.github.muntasimulhaque.hadith.ui.glyph.Glyph
import io.github.muntasimulhaque.hadith.ui.glyph.GlyphIcon
import io.github.muntasimulhaque.hadith.ui.kit.Hairline
import io.github.muntasimulhaque.hadith.ui.kit.withProphetsMark
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.Space
import io.github.muntasimulhaque.hadith.ui.theme.bookArabic
import io.github.muntasimulhaque.hadith.ui.theme.bookEnglish
import io.github.muntasimulhaque.hadith.ui.theme.chapterArabic
import io.github.muntasimulhaque.hadith.ui.theme.chapterEnglish
import io.github.muntasimulhaque.hadith.ui.theme.readingArabic
import io.github.muntasimulhaque.hadith.ui.theme.readingEnglish
import io.github.muntasimulhaque.hadith.ui.theme.readingEnglishNarrator
import io.github.muntasimulhaque.hadith.ui.theme.uiNumber

/** A book's head: the hairline, its number in the rubric, and its two names in ink. */
@Composable
fun BookHead(book: Book, step: Int) {
    val palette = LocalPalette.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = Space.bookTop, bottom = Space.bookToChapter)
            .semantics(mergeDescendants = true) { heading() },
    ) {
        Hairline()
        Text(
            stringResource(R.string.reading_book_label, book.number),
            style = uiNumber(),
            color = palette.rubric,
            modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
        )
        if (book.titleAr.isNotBlank()) {
            Text(
                book.titleAr,
                style = bookArabic(step).copy(textDirection = TextDirection.Rtl),
                color = palette.ink,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (book.titleEn.isNotBlank()) {
            Text(
                book.titleEn,
                style = bookEnglish(),
                color = palette.ink,
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
            )
        }
    }
}

/**
 * A chapter's head: the author's Arabic title over its English one, in the rubric.
 *
 * A chapter the source left untitled draws no bare bab and no Book N line: the
 * book's head above it already says where the reader is (owner decision, 0.3).
 */
@Composable
fun ChapterHead(chapter: Chapter, step: Int) {
    val palette = LocalPalette.current
    if (chapter.bareArabic && chapter.bareEnglish) {
        Spacer(Modifier.height(0.dp))
        return
    }
    val showArabic = !chapter.bareArabic && chapter.titleAr.isNotBlank()
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = Space.chapterTop, bottom = Space.chapterToHadith)
            .semantics(mergeDescendants = true) { heading() },
    ) {
        if (showArabic) {
            Text(
                chapter.titleAr,
                style = chapterArabic(step).copy(textDirection = TextDirection.Rtl),
                color = palette.rubric,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (!chapter.bareEnglish && chapter.titleEn.isNotBlank()) {
            Text(
                chapter.titleEn,
                style = chapterEnglish(step),
                color = palette.rubric,
                modifier = Modifier.fillMaxWidth().padding(top = if (showArabic) Space.chapterGap else 0.dp),
            )
        }
    }
}

/**
 * A narration: its Arabic, its translation, and its number at the foot.
 *
 * The texts arrive with their paragraphs joined by a newline, and the page
 * keeps them as paragraphs. Every narration of the two books is graded
 * Sahih, so the page prints no grade; the card keeps it (owner decision, 0.3;
 * 0.1 printed it on every row).
 */
@Composable
fun HadithRow(
    entry: ReadingItem.Entry,
    translation: Boolean,
    step: Int,
    saved: Boolean,
    onClick: () -> Unit,
    cardLabel: String,
) {
    val palette = LocalPalette.current
    val hadith = entry.hadith
    val reference = hadith.reference.toString()
    val arabicParagraphs = remember(hadith.arabic) {
        hadith.arabic.split('\n').filter { it.isNotBlank() }
    }
    val englishParagraphs = remember(hadith.english) {
        hadith.english.split('\n').filter { it.isNotBlank() }
    }
    val markedParagraphs = remember(englishParagraphs, step) {
        englishParagraphs.map { withProphetsMark(it, step) }
    }
    Box(Modifier.fillMaxWidth()) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(top = Space.rowTop, bottom = Space.rowBottom),
        ) {
        arabicParagraphs.forEachIndexed { index, paragraph ->
            Text(
                paragraph,
                style = readingArabic(step).copy(textDirection = TextDirection.Rtl),
                color = palette.readingInk,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (index == 0) 0.dp else Space.paragraph),
            )
        }
        if (translation) {
            englishParagraphs.forEachIndexed { index, paragraph ->
                val narratorLine = index == 0 && paragraph.startsWith("Narrated") &&
                    paragraph.trimEnd().endsWith(":")
                Text(
                    markedParagraphs[index],
                    style = if (narratorLine) readingEnglishNarrator(step) else readingEnglish(step),
                    color = palette.readingInk,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (index == 0) Space.arabicToEnglish else Space.paragraph),
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(top = Space.englishToFoot),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.weight(1f))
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
        // The narration stays a set of readable text nodes for TalkBack; the
        // transparent door over it is the one button, so a long hadith is
        // never announced as one enormous link (owner decision, 0.4).
        Box(
            Modifier
                .matchParentSize()
                .clickable(
                    onClickLabel = cardLabel.replace("%1\$s", reference),
                    role = Role.Button,
                    onClick = onClick,
                )
                .semantics { contentDescription = cardLabel.replace("%1\$s", reference) },
        )
    }
}
