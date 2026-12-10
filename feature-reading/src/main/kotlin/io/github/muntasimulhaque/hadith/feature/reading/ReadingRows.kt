package io.github.muntasimulhaque.hadith.feature.reading

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import io.github.muntasimulhaque.hadith.core.Book
import io.github.muntasimulhaque.hadith.core.Chapter
import io.github.muntasimulhaque.hadith.core.Hadith
import io.github.muntasimulhaque.hadith.core.bareArabic
import io.github.muntasimulhaque.hadith.core.bareEnglish
import io.github.muntasimulhaque.hadith.core.paragraphs
import io.github.muntasimulhaque.hadith.ui.kit.withProphetsMark
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.Space
import io.github.muntasimulhaque.hadith.ui.theme.chapterArabic
import io.github.muntasimulhaque.hadith.ui.theme.chapterEnglish
import io.github.muntasimulhaque.hadith.ui.theme.readingArabic
import io.github.muntasimulhaque.hadith.ui.theme.readingEnglish
import io.github.muntasimulhaque.hadith.ui.theme.readingEnglishNarrator
import kotlinx.coroutines.flow.distinctUntilChanged

/** One hadith, its book, and its chapter, as the page draws it. */
data class ReadingPage(
    val hadith: Hadith,
    val book: Book?,
    val chapter: Chapter?,
    val chapterStart: Boolean,
)

/**
 * A page: the chapter's opening when this is its first hadith, then the
 * Arabic, then the English. The text is text; the page is not a button, it
 * carries no number, no grade, and no saved mark. The number is the folio at
 * the foot of the page (owner decision, 0.6).
 *
 * The gaps come from the type, not from a fixed dp, so they grow with the
 * reader's step. The Arabic is right aligned; the English is left aligned and
 * never justified (owner decision, 0.6).
 */
@Composable
fun ReadingPageView(
    page: ReadingPage,
    translation: Boolean,
    step: Int,
    initialOffset: Int,
    onOffset: (Int) -> Unit,
    onPrevious: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null,
) {
    val palette = LocalPalette.current
    val density = LocalDensity.current
    val hadith = page.hadith
    val arabicStyle = readingArabic(step)
    val englishStyle = readingEnglish(step)
    val arabicParagraphs = remember(hadith.arabic) { paragraphs(hadith.arabic) }
    val englishParagraphs = remember(hadith.english) { paragraphs(hadith.english) }
    val markedParagraphs = remember(englishParagraphs, step) {
        englishParagraphs.map { withProphetsMark(it, step) }
    }
    val paragraphGap = with(density) { arabicStyle.fontSize.toDp() * 0.6f }
    val englishGap = with(density) { englishStyle.fontSize.toDp() * 0.6f }
    val afterArabic = with(density) { englishStyle.fontSize.toDp() * 1.25f }
    val measure = with(density) {
        (englishStyle.fontSize.toDp() * 34f).coerceAtMost(Space.measure)
    }
    val scroll = rememberScrollState(initialOffset)
    LaunchedEffect(scroll) {
        snapshotFlow { scroll.value }.distinctUntilChanged().collect { onOffset(it) }
    }

    // A gesture needs a single-pointer alternative: a reader who cannot swipe
    // finds the same two moves as actions on the page itself, without
    // reaching back to the head (owner decision, 0.6).
    val previousLabel = stringResource(R.string.reading_previous)
    val nextLabel = stringResource(R.string.reading_next)
    val actions = buildList {
        if (onPrevious != null) add(CustomAccessibilityAction(previousLabel) { onPrevious(); true })
        if (onNext != null) add(CustomAccessibilityAction(nextLabel) { onNext(); true })
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .semantics { if (actions.isNotEmpty()) customActions = actions },
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            Modifier
                .widthIn(max = measure)
                .fillMaxWidth()
                .verticalScroll(scroll)
                .padding(start = Space.page, end = Space.page, top = 16.dp, bottom = 24.dp),
        ) {
            if (page.chapterStart && page.chapter != null) {
                ChapterHead(page.chapter, step)
            }
            arabicParagraphs.forEachIndexed { index, paragraph ->
                Text(
                    paragraph,
                    style = arabicStyle.copy(textDirection = TextDirection.Rtl),
                    color = palette.readingInk,
                    textAlign = TextAlign.Start,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (index == 0) 0.dp else paragraphGap),
                )
            }
            if (translation) {
                englishParagraphs.forEachIndexed { index, paragraph ->
                    val narrator = index == 0 && paragraph.startsWith("Narrated") &&
                        paragraph.trimEnd().endsWith(":")
                    Text(
                        markedParagraphs[index],
                        style = if (narrator) readingEnglishNarrator(step) else englishStyle,
                        color = palette.readingInk,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = if (index == 0) afterArabic else englishGap),
                    )
                }
            }
        }
    }
}

/**
 * The author's chapter head: the body's size, the Arabic in the teal and the
 * English in muted ink. It appears only on the chapter's first page. A chapter
 * the source left untitled draws nothing; the head's book already says where
 * the reader is (owner decision, 0.3; 0.6).
 */
@Composable
fun ChapterHead(chapter: Chapter, step: Int) {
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
                style = chapterArabic(step).copy(textDirection = TextDirection.Rtl),
                color = palette.teal,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (!chapter.bareEnglish && chapter.titleEn.isNotBlank()) {
            Text(
                chapter.titleEn,
                style = chapterEnglish(step),
                color = palette.muted,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (showArabic) Space.chapterGap else 0.dp),
            )
        }
    }
}
