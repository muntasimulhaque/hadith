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
import androidx.compose.ui.text.style.TextOverflow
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
import io.github.muntasimulhaque.hadith.ui.theme.arabicParagraphGap
import io.github.muntasimulhaque.hadith.ui.theme.chapterArabic
import io.github.muntasimulhaque.hadith.ui.theme.chapterBottomGap
import io.github.muntasimulhaque.hadith.ui.theme.chapterEnglish
import io.github.muntasimulhaque.hadith.ui.theme.chapterLanguageGap
import io.github.muntasimulhaque.hadith.ui.theme.chapterTopGap
import io.github.muntasimulhaque.hadith.ui.theme.englishParagraphGap
import io.github.muntasimulhaque.hadith.ui.theme.languageGap
import io.github.muntasimulhaque.hadith.ui.theme.readingArabic
import io.github.muntasimulhaque.hadith.ui.theme.readingEnglish
import io.github.muntasimulhaque.hadith.ui.theme.readingEnglishNarrator
import io.github.muntasimulhaque.hadith.ui.theme.runningHead
import io.github.muntasimulhaque.hadith.ui.theme.runningHeadGap
import kotlinx.coroutines.flow.distinctUntilChanged

/** One hadith, its book, and its chapter, as the page draws it. */
data class ReadingPage(
    val hadith: Hadith,
    val book: Book?,
    val chapter: Chapter?,
    val chapterStart: Boolean,
)

/**
 * A page: the running head, the chapter's opening when this is its first
 * hadith, then the Arabic, then the English. The text is text; the page is not
 * a button, it carries no grade and no saved mark. The number lives in the
 * running head, not in a folio at the foot (owner decision, 0.7; 0.6).
 *
 * The gaps come from the type, not from a fixed dp, so they grow with the
 * reader's step. The chapter head is a centred block; the Arabic is right
 * aligned; the English is left aligned and never justified (owner decision, 0.7; 0.6).
 */
@Composable
fun ReadingPageView(
    page: ReadingPage,
    collectionTitle: String,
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
    val paragraphGap = with(density) { arabicParagraphGap(step).toDp() }
    val englishGap = with(density) { englishParagraphGap(step).toDp() }
    val afterArabic = with(density) { languageGap(step).toDp() }
    val runningGap = with(density) { runningHeadGap(step).toDp() }
    val measure = with(density) {
        (englishStyle.fontSize.toDp() * 34f).coerceAtMost(Space.measure)
    }
    val scroll = rememberScrollState(initialOffset)
    LaunchedEffect(scroll) {
        snapshotFlow { scroll.value }.distinctUntilChanged().collect { onOffset(it) }
    }

    // A gesture needs a single-pointer alternative: a reader who cannot swipe
    // finds the same two moves as actions on the page itself, without
    // reaching back to the toolbar (owner decision, 0.6).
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
                .padding(start = Space.page, end = Space.page, top = 16.dp, bottom = 32.dp),
        ) {
            ReadingRunningHead(
                collection = collectionTitle,
                book = page.book?.titleEn,
                number = hadith.reference.number,
            )
            val chapter = page.chapter
            val headShown = page.chapterStart && chapter != null &&
                !(chapter.bareArabic && chapter.bareEnglish)
            if (headShown) {
                ChapterHead(chapter, step)
            }
            arabicParagraphs.forEachIndexed { index, paragraph ->
                Text(
                    paragraph,
                    style = arabicStyle.copy(textDirection = TextDirection.Rtl),
                    color = palette.readingInk,
                    textAlign = TextAlign.Start,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (index == 0) (if (headShown) 0.dp else runningGap) else paragraphGap),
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
 * The page's running head: the collection and the book on one line, the
 * hadith's number on the next. The number gets its own line so a long book
 * title can never ellipsize it; the collection line may ellipsize, the number
 * may not. It is metadata, not a heading, so it is Inter and muted, with the
 * number in the teal (owner decision, 0.7).
 */
@Composable
fun ReadingRunningHead(collection: String, book: String?, number: String) {
    val palette = LocalPalette.current
    val title = if (book.isNullOrBlank()) collection else collection + " · " + book
    Column(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            title,
            style = runningHead(),
            color = palette.muted,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            stringResource(R.string.reading_hadith_number, number),
            style = runningHead(),
            color = palette.teal,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
        )
    }
}

/**
 * The author's chapter head: a centred block, the body's Arabic title a
 * heading cut above the body, the English title the body's size in SemiBold
 * and muted. The heading's own leading is tighter than the body's, and the
 * Arabic and English titles sit close together; the air is around the pair,
 * before the first narration. It appears only on the chapter's first page. A
 * chapter the source left untitled draws nothing; the running head already
 * says where the reader is (owner decision, 0.3; 0.7).
 */
@Composable
fun ChapterHead(chapter: Chapter, step: Int) {
    val palette = LocalPalette.current
    if (chapter.bareArabic && chapter.bareEnglish) return
    val density = LocalDensity.current
    val top = with(density) { chapterTopGap(step).toDp() }
    val bottom = with(density) { chapterBottomGap(step).toDp() }
    val languageGap = with(density) { chapterLanguageGap(step).toDp() }
    val showArabic = !chapter.bareArabic && chapter.titleAr.isNotBlank()
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = top, bottom = bottom)
            .semantics(mergeDescendants = true) { heading() },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (showArabic) {
            Text(
                chapter.titleAr,
                style = chapterArabic(step).copy(textDirection = TextDirection.Rtl),
                color = palette.teal,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (!chapter.bareEnglish && chapter.titleEn.isNotBlank()) {
            Text(
                chapter.titleEn,
                style = chapterEnglish(step),
                color = palette.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (showArabic) languageGap else 0.dp),
            )
        }
    }
}
