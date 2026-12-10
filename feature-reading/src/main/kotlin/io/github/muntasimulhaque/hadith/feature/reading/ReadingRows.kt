package io.github.muntasimulhaque.hadith.feature.reading

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import io.github.muntasimulhaque.hadith.core.paragraphs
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

/**
 * A book's head: the hairline, its two names, and no "Book 1" label.
 *
 * The bar already says which collection the reader is in, and the Arabic
 * title says "kitab" itself. A third "book" on the page made one word mean
 * two things (owner decision, 0.5).
 */
@Composable
fun BookHead(book: Book) {
    val palette = LocalPalette.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = Space.bookTop, bottom = Space.bookToChapter)
            .semantics(mergeDescendants = true) { heading() },
    ) {
        Hairline()
        if (book.titleAr.isNotBlank()) {
            Text(
                book.titleAr,
                style = bookArabic().copy(textDirection = TextDirection.Rtl),
                color = palette.ink,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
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
 * A chapter's head: the author's Arabic title in the rubric, its English in
 * muted ink. The translation is a translation; it does not need to be red
 * too (owner decision, 0.5). A chapter the source left untitled draws
 * nothing; the book's head above it already says where the reader is (owner
 * decision, 0.3).
 */
@Composable
fun ChapterHead(chapter: Chapter) {
    val palette = LocalPalette.current
    if (chapter.bareArabic && chapter.bareEnglish) return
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
                style = chapterArabic().copy(textDirection = TextDirection.Rtl),
                color = palette.rubric,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (!chapter.bareEnglish && chapter.titleEn.isNotBlank()) {
            Text(
                chapter.titleEn,
                style = chapterEnglish(),
                color = palette.muted,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (showArabic) Space.chapterGap else 0.dp),
            )
        }
    }
}

/**
 * A narration: its Arabic, its translation, and its number at the foot.
 *
 * The database separates paragraphs with a blank line. A single newline is a
 * br inside a paragraph, so the page keeps the paragraph and draws the line
 * break without a paragraph gap (owner decision, 0.5). The texts arrive with
 * their paragraphs joined; every narration of the two books is graded Sahih,
 * so the page prints no grade; the actions strip keeps it (owner decision, 0.3; 0.1 printed it on every row).
 */
@Composable
fun HadithRow(
    entry: ReadingItem.Entry,
    translation: Boolean,
    step: Int,
    saved: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalPalette.current
    val hadith = entry.hadith
    val reference = hadith.reference.toString()
    val actionsLabel = stringResource(R.string.card_actions)
    val arabicParagraphs = remember(hadith.arabic) { paragraphs(hadith.arabic) }
    val englishParagraphs = remember(hadith.english) { paragraphs(hadith.english) }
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
        // never announced as one enormous link (owner decision, 0.4). The
        // door draws no ripple across the text; the actions strip is the
        // answer to the touch (owner decision, 0.5).
        val interaction = remember { MutableInteractionSource() }
        Box(
            Modifier
                .matchParentSize()
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClickLabel = actionsLabel.replace("%1\$s", reference),
                    role = Role.Button,
                    onClick = onClick,
                )
                .semantics { contentDescription = actionsLabel.replace("%1\$s", reference) },
        )
    }
}
