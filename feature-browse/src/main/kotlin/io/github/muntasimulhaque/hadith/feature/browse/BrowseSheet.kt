package io.github.muntasimulhaque.hadith.feature.browse

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.muntasimulhaque.hadith.core.Book
import io.github.muntasimulhaque.hadith.core.Chapter
import io.github.muntasimulhaque.hadith.core.ChapterPlace
import io.github.muntasimulhaque.hadith.core.Collection
import io.github.muntasimulhaque.hadith.core.Hadith
import io.github.muntasimulhaque.hadith.core.Reference
import io.github.muntasimulhaque.hadith.core.bareArabic
import io.github.muntasimulhaque.hadith.core.bareEnglish
import io.github.muntasimulhaque.hadith.core.place
import io.github.muntasimulhaque.hadith.ui.glyph.Glyph
import io.github.muntasimulhaque.hadith.ui.glyph.GlyphIcon
import io.github.muntasimulhaque.hadith.ui.kit.AppSheet
import io.github.muntasimulhaque.hadith.ui.kit.EmptyNote
import io.github.muntasimulhaque.hadith.ui.kit.GlyphButton
import io.github.muntasimulhaque.hadith.ui.kit.TextButton
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.Space
import io.github.muntasimulhaque.hadith.ui.theme.uiLabelMedium
import io.github.muntasimulhaque.hadith.ui.theme.uiListArabic
import io.github.muntasimulhaque.hadith.ui.theme.uiMuted
import io.github.muntasimulhaque.hadith.ui.theme.uiNumber
import io.github.muntasimulhaque.hadith.ui.theme.uiRowTitle

/** What Contents draws, handed from the app. */
data class BrowseUi(
    val tab: BrowseTab = BrowseTab.Bukhari,
    val collection: Collection = Collection.Bukhari,
    val book: Int? = null,
    val books: List<Book> = emptyList(),
    val chapters: List<Chapter> = emptyList(),
    val current: ChapterPlace? = null,
    val currentReference: Reference? = null,
    val currentBookTitle: String = "",
    val history: List<Hadith> = emptyList(),
    val historyLoading: Boolean = false,
    val booksLoading: Boolean = false,
    val bookTitles: Map<String, String> = emptyMap(),
)

/** Every sentence Contents, Last Read, and Saved say, in one place. */
data class BrowseStrings(
    val title: String,
    val bukhari: String,
    val muslim: String,
    val lastRead: String,
    val saved: String,
    val close: String,
    val back: String,
    val search: String,
    val emptyTitle: String,
    val emptyBody: String,
    val lastReadEmptyTitle: String,
    val lastReadEmptyBody: String,
    val savedEmptyTitle: String,
    val savedEmptyBody: String,
    val savedRemoved: String,
    val remove: String,
)

/**
 * Contents: four doors at the top, then the chosen list. The two collections
 * open their books; a book opens its chapters; Last Read opens the reader's
 * last places; Saved opens what they kept. The four doors stay visible at the
 * top level, so switching is one tap; only a book's chapters step them aside,
 * the way a detail page does (owner decision, 0.7).
 *
 * The doors are words, not cards: no counts, no Arabic names, no glyphs, no
 * descriptions. The list below carries the content. A row with a chevron is a
 * row inside a list; the doors are buttons (owner decision, 0.7).
 */
@Composable
fun BrowseSheet(
    ui: BrowseUi,
    strings: BrowseStrings,
    saved: List<Hadith>,
    translation: Boolean,
    undoVisible: Boolean,
    undoLabel: String,
    onTab: (BrowseTab) -> Unit,
    onBook: (Int?) -> Unit,
    onBack: () -> Unit,
    onOpenChapter: (Chapter) -> Unit,
    onOpen: (Reference) -> Unit,
    onRemoveSaved: (Reference) -> Unit,
    onUndo: () -> Unit,
    onSearch: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalPalette.current
    val selectedBook = remember(ui.books, ui.book) { ui.books.firstOrNull { it.number == ui.book } }
    val title = if (ui.book != null) selectedBook?.titleEn ?: strings.title else strings.title
    val chapters = remember(ui.chapters, ui.book) {
        ui.book?.let { number -> ui.chapters.filter { it.bookNumber == number } }.orEmpty()
    }
    val listState = rememberLazyListState()
    LaunchedEffect(ui.tab, ui.book, ui.current, ui.books, ui.chapters) {
        val target = when {
            ui.tab == BrowseTab.LastRead || ui.tab == BrowseTab.Saved -> 0
            ui.book == null -> ui.books.indexOfFirst { it.number == ui.current?.book }.takeIf { it >= 0 } ?: 0
            else -> chapters.indexOfFirst { it.place == ui.current }.takeIf { it >= 0 } ?: 0
        }
        listState.scrollToItem(target)
    }

    AppSheet(
        title = title,
        onDismiss = onDismiss,
        closeDescription = strings.close,
        backDescription = strings.back,
        onBack = if (ui.book != null) onBack else null,
        trailing = {
            GlyphButton(Glyph.Search, strings.search, onSearch)
        },
        full = true,
    ) {
        if (ui.book == null) {
            BrowseTabs(
                selected = ui.tab,
                strings = strings,
                onTab = onTab,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
        when (ui.tab) {
            BrowseTab.LastRead -> {
                if (ui.historyLoading && ui.history.isEmpty()) {
                    Box(Modifier.fillMaxWidth().weight(1f))
                } else {
                    HistoryList(
                        hadiths = ui.history,
                        strings = strings,
                        bookTitles = ui.bookTitles,
                        translation = translation,
                        current = ui.currentReference,
                        onOpen = onOpen,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            BrowseTab.Saved -> {
                SavedList(
                    hadiths = saved,
                    strings = strings,
                    bookTitles = ui.bookTitles,
                    translation = translation,
                    onOpen = onOpen,
                    onRemove = onRemoveSaved,
                    modifier = Modifier.weight(1f),
                )
                if (undoVisible) {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(strings.savedRemoved, style = uiMuted(), color = palette.muted, modifier = Modifier.weight(1f))
                        TextButton(undoLabel, onUndo)
                    }
                }
            }
            BrowseTab.Bukhari, BrowseTab.Muslim -> {
                if (ui.book == null) {
                    if (ui.books.isEmpty() && ui.booksLoading) {
                        Box(Modifier.fillMaxWidth().weight(1f))
                    } else if (ui.books.isEmpty()) {
                        EmptyNote(strings.emptyTitle, strings.emptyBody)
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            contentPadding = PaddingValues(bottom = 48.dp),
                        ) {
                            items(ui.books, key = { "b:" + it.number }) { book ->
                                BookRow(
                                    book = book,
                                    current = ui.current?.book == book.number,
                                    onClick = { onBook(book.number) },
                                )
                            }
                        }
                    }
                } else {
                    if (chapters.isEmpty()) {
                        EmptyNote(strings.emptyTitle, strings.emptyBody)
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            contentPadding = PaddingValues(bottom = 48.dp),
                        ) {
                            items(chapters, key = { "c:" + it.bookNumber + ":" + it.chapterId }) { chapter ->
                                ChapterRow(
                                    chapter = chapter,
                                    chosen = chapter.place == ui.current,
                                    onClick = { onOpenChapter(chapter) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookRow(book: Book, current: Boolean, onClick: () -> Unit) {
    val palette = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .background(if (current) palette.tealSelected else Color.Transparent, RoundedCornerShape(Space.buttonCorner))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 8.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CurrentBar(current)
        Spacer(Modifier.width(10.dp))
        Text(
            book.number.toString(),
            style = uiNumber(),
            color = palette.teal,
            modifier = Modifier.width(32.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(
                book.titleEn,
                style = uiRowTitle(),
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (book.titleAr.isNotBlank()) {
                Text(
                    book.titleAr,
                    style = uiListArabic().copy(textDirection = TextDirection.Rtl),
                    color = palette.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 1.dp),
                )
            }
        }
        GlyphIcon(Glyph.ChevronRight, palette.muted, size = 18)
    }
}

@Composable
private fun ChapterRow(chapter: Chapter, chosen: Boolean, onClick: () -> Unit) {
    val palette = LocalPalette.current
    val showArabic = !chapter.bareArabic && chapter.titleAr.isNotBlank()
    val showEnglish = !chapter.bareEnglish && chapter.titleEn.isNotBlank()
    Row(
        Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .background(if (chosen) palette.tealSelected else Color.Transparent, RoundedCornerShape(Space.buttonCorner))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 8.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CurrentBar(chosen)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            if (!showArabic && !showEnglish) {
                Text(
                    stringResource(R.string.browse_chapter_fallback, chapter.number),
                    style = uiRowTitle(),
                    color = palette.ink,
                )
            }
            if (showEnglish) {
                Text(
                    chapter.titleEn,
                    style = uiRowTitle(),
                    color = palette.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (showArabic) {
                Text(
                    chapter.titleAr,
                    style = uiListArabic().copy(textDirection = TextDirection.Rtl),
                    color = if (chosen) palette.teal else palette.readingInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = if (showEnglish) 2.dp else 0.dp),
                )
            }
            if (chapter.firstNumber.isNotBlank()) {
                Text(
                    stringResource(R.string.browse_chapter_begins, chapter.firstNumber),
                    style = uiMuted(),
                    color = palette.muted,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        GlyphIcon(Glyph.ChevronRight, palette.muted, size = 18)
    }
}

@Composable
internal fun CurrentBar(current: Boolean) {
    val palette = LocalPalette.current
    if (current) {
        Box(
            Modifier
                .width(2.dp)
                .height(28.dp)
                .background(palette.teal, RoundedCornerShape(1.dp))
        )
    } else {
        Spacer(Modifier.width(2.dp))
    }
}
