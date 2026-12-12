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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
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
import io.github.muntasimulhaque.hadith.core.Explanation
import io.github.muntasimulhaque.hadith.core.Hadith
import io.github.muntasimulhaque.hadith.core.bareArabic
import io.github.muntasimulhaque.hadith.core.bareEnglish
import io.github.muntasimulhaque.hadith.core.labelNumber
import io.github.muntasimulhaque.hadith.core.paragraphs
import io.github.muntasimulhaque.hadith.ui.kit.TextButton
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
import io.github.muntasimulhaque.hadith.ui.theme.uiMuted
import kotlinx.coroutines.flow.distinctUntilChanged

/** One hadith, its book, and its chapter, as the page draws it. */
data class ReadingPage(
    val hadith: Hadith,
    val book: Book?,
    val chapter: Chapter?,
    val chapterStart: Boolean,
    val explanation: Explanation? = null,
)

/**
 * A page: the running head, the chapter's head (its title and, when the author
 * wrote one, the chapter's introduction) when this is the chapter's first
 * hadith, then the Arabic, then the English. The text is text; the page is not
 * a button, it carries no grade and no saved mark. The number lives in the
 * running head, not in a folio at the foot (owner decision, 1.2; 0.8; 0.7;
 * 0.6).
 *
 * The gaps come from the type, not from a fixed dp, so they grow with the
 * reader's step. The chapter head is a centered block; the Arabic is right
 * aligned; the English is left aligned and never justified (owner decision, 0.8;
 * 0.7; 0.6).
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
    onShowBar: () -> Unit = {},
    onBarScroll: (Float) -> Float = { 0f },
    onBarSettled: () -> Unit = {},
    onExplanation: () -> Unit = {},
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
    val measure = Space.measure
    val scroll = rememberScrollState(initialOffset)
    val consumeBar by rememberUpdatedState(onBarScroll)
    val settleBar by rememberUpdatedState(onBarSettled)
    val barScroll = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val consumed = consumeBar(available.y)
                return Offset(0f, consumed)
            }
        }
    }
    LaunchedEffect(scroll) {
        snapshotFlow { scroll.value }.distinctUntilChanged().collect { onOffset(it) }
    }
    LaunchedEffect(scroll) {
        snapshotFlow { scroll.isScrollInProgress }.distinctUntilChanged().collect { scrolling ->
            if (!scrolling) settleBar()
        }
    }

    // A gesture needs a single-pointer alternative: a reader who cannot swipe
    // finds the same two moves as actions on the page itself, without
    // reaching back to the toolbar (owner decision, 0.6). The bar is the
    // page's own chrome, so the page also carries the way back to it: a tap
    // on the paper, and the same action for a screen reader
    // (owner decision, 1.1; 0.9 had no tap).
    val previousLabel = stringResource(R.string.reading_previous)
    val nextLabel = stringResource(R.string.reading_next)
    val showBarLabel = stringResource(R.string.reading_show_bar)
    val actions = buildList {
        add(CustomAccessibilityAction(showBarLabel) { onShowBar(); true })
        if (onPrevious != null) add(CustomAccessibilityAction(previousLabel) { onPrevious(); true })
        if (onNext != null) add(CustomAccessibilityAction(nextLabel) { onNext(); true })
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .pointerInput(Unit) { detectTapGestures(onTap = { onShowBar() }) }
            .semantics { if (actions.isNotEmpty()) customActions = actions },
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            Modifier
                .widthIn(max = measure)
                .fillMaxWidth()
                .nestedScroll(barScroll)
                .verticalScroll(scroll)
                .padding(start = Space.page, end = Space.page, top = 16.dp, bottom = 24.dp),
        ) {
            ReadingRunningHead(
                collection = collectionTitle,
                book = page.book?.titleEn,
                bookNumber = hadith.bookNumber,
                number = hadith.reference.number,
                inBookNumber = hadith.inBookNumber,
            )
            val headChapter = page.chapter?.takeIf { page.chapterStart }
            val headShown = headChapter != null
            if (headChapter != null) {
                ChapterHead(headChapter, step, translation)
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
                if (englishParagraphs.isEmpty() && hadith.english.isBlank()) {
                    Text(
                        stringResource(R.string.reading_translation_missing),
                        style = uiMuted(),
                        color = palette.muted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = afterArabic),
                    )
                }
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
            if (page.explanation != null) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = afterArabic),
                    contentAlignment = Alignment.Center,
                ) {
                    TextButton(stringResource(R.string.reading_explanation), onExplanation)
                }
            }
        }
    }
}

/**
 * The page's running head: the collection and the hadith's number as one
 * citation, then the book, then the book's own number in parentheses. It is
 * metadata, not a heading, so it is Inter and muted, the number in the same
 * ink as the rest (owner decision, 1.4; 1.1; 0.9; 0.8; 0.7). The line wraps
 * when a long book or the locator needs it; nothing is ellipsized, the
 * citation never splits, and the locator stays whole (owner decision, 1.4;
 * 1.1; 0.9 made the number a fixed end and cut the title).
 */
@Composable
fun ReadingRunningHead(
    collection: String,
    book: String?,
    bookNumber: Int,
    number: String,
    inBookNumber: Int,
) {
    val locator = if (bookNumber > 0) {
        stringResource(R.string.reading_in_book, bookNumber, inBookNumber)
    } else {
        stringResource(R.string.reading_introduction_narration, inBookNumber)
    }
    Text(
        runningHeadText(
            collection = collection,
            book = book,
            number = number,
            locator = locator,
        ),
        style = runningHead(),
        color = LocalPalette.current.muted,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

/**
 * The head's one string. The citation's space is no-break, so the collection
 * and the number stay together; the spaces around a middot are no-break, so a
 * line never opens with a separator; and the locator's spaces are no-break, so
 * it stays whole. The book is what wraps (owner decision, 1.4; 1.1).
 */
fun runningHeadText(collection: String, book: String?, number: String, locator: String): String {
    val citation = collection + "\u00A0" + number.replace(" ", "\u00A0")
    val place = if (book.isNullOrBlank()) "" else "\u00A0· " + book
    val located = if (locator.isBlank()) "" else "\u00A0(" + locator.replace(" ", "\u00A0") + ")"
    return citation + place + located
}

/**
 * The author's chapter head: a centered title block, then the author's own
 * introduction when the source gave one.
 *
 * The Arabic title wears Kitab's Bold cut at the body's size, tighter, in the
 * teal; the English title is the body's size in SemiBold and muted. The pair
 * sits close, with more air below it than above, so the narration begins
 * after a section break and not as another paragraph. It appears only on the
 * chapter's first page. A chapter the source left untitled draws the app's
 * own chapter number, never a title borrowed from another edition: the reader
 * still knows a chapter has begun (owner decision, 1.3; 0.9; 0.8; 0.3; 0.7).
 *
 * The introduction is the chapter endpoint's own text, set one step under the
 * reading so it is the author's voice beside the narration and not a second
 * narration. It is always inline, never a reveal: the page's saved offset is
 * absolute, and a block that opens and closes would move the reader's place
 * under the text. The English follows the reader's translation choice, and
 * the label is the app's, not the book's (owner decision, 1.2).
 */
@Composable
fun ChapterHead(chapter: Chapter, step: Int, translation: Boolean) {
    val palette = LocalPalette.current
    val introArabic = remember(chapter.introAr) { paragraphs(chapter.introAr) }
    val introEnglish = remember(chapter.introEn) { paragraphs(chapter.introEn) }
    val showArabic = !chapter.bareArabic && chapter.titleAr.isNotBlank()
    val showEnglish = !chapter.bareEnglish && chapter.titleEn.isNotBlank()
    val showLabel = !showArabic && !showEnglish
    val showIntroArabic = introArabic.isNotEmpty()
    val showIntroEnglish = translation && introEnglish.isNotEmpty()
    if (!showArabic && !showEnglish && !showLabel && !showIntroArabic && !showIntroEnglish) return
    val introStep = (step - 1).coerceAtLeast(1)
    val density = LocalDensity.current
    val top = with(density) { chapterTopGap(step).toDp() }
    val bottom = with(density) { chapterBottomGap(step).toDp() }
    val languageGap = with(density) { chapterLanguageGap(step).toDp() }
    val titleGap = with(density) { chapterBottomGap(step).toDp() }
    val labelGap = with(density) { chapterLanguageGap(step).toDp() }
    val arabicGap = with(density) { arabicParagraphGap(introStep).toDp() }
    val englishGap = with(density) { englishParagraphGap(introStep).toDp() }
    val introLanguageGap = with(density) { languageGap(introStep).toDp() }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = top, bottom = bottom),
    ) {
        if (showArabic || showEnglish || showLabel) {
            Column(
                Modifier
                    .fillMaxWidth()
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
                if (showEnglish) {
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
                if (showLabel) {
                    Text(
                        if (chapter.labelNumber.isEmpty()) {
                            stringResource(R.string.reading_chapter_introduction_label)
                        } else {
                            stringResource(R.string.reading_chapter_number, chapter.labelNumber)
                        },
                        style = chapterEnglish(step),
                        color = palette.muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        if (showIntroArabic || showIntroEnglish) {
            Text(
                stringResource(R.string.reading_chapter_introduction),
                style = uiMuted(),
                color = palette.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (showArabic || showEnglish || showLabel) titleGap else 0.dp),
            )
            introArabic.forEachIndexed { index, paragraph ->
                Text(
                    paragraph,
                    style = readingArabic(introStep).copy(textDirection = TextDirection.Rtl),
                    color = palette.readingInk,
                    textAlign = TextAlign.Start,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (index == 0) labelGap else arabicGap),
                )
            }
            if (showIntroEnglish) {
                introEnglish.forEachIndexed { index, paragraph ->
                    Text(
                        withProphetsMark(paragraph, introStep),
                        style = readingEnglish(introStep),
                        color = palette.readingInk,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                top = if (index == 0) {
                                    if (showIntroArabic) introLanguageGap else labelGap
                                } else {
                                    englishGap
                                },
                            ),
                    )
                }
            }
        }
    }
}
