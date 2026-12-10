package io.github.muntasimulhaque.hadith.feature.browse

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.muntasimulhaque.hadith.core.Book
import io.github.muntasimulhaque.hadith.core.Chapter
import io.github.muntasimulhaque.hadith.core.ChapterPlace
import io.github.muntasimulhaque.hadith.core.Collection
import io.github.muntasimulhaque.hadith.core.Normalize
import io.github.muntasimulhaque.hadith.core.bareArabic
import io.github.muntasimulhaque.hadith.core.bareEnglish
import io.github.muntasimulhaque.hadith.core.place
import io.github.muntasimulhaque.hadith.ui.glyph.Glyph
import io.github.muntasimulhaque.hadith.ui.glyph.GlyphIcon
import io.github.muntasimulhaque.hadith.ui.kit.ActionRow
import io.github.muntasimulhaque.hadith.ui.kit.AppSheet
import io.github.muntasimulhaque.hadith.ui.kit.ChoiceRow
import io.github.muntasimulhaque.hadith.ui.kit.EmptyNote
import io.github.muntasimulhaque.hadith.ui.kit.GlyphButton
import io.github.muntasimulhaque.hadith.ui.kit.Hairline
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.Space
import io.github.muntasimulhaque.hadith.ui.theme.uiLabelMedium
import io.github.muntasimulhaque.hadith.ui.theme.uiListArabic
import io.github.muntasimulhaque.hadith.ui.theme.uiMuted
import io.github.muntasimulhaque.hadith.ui.theme.uiNumber
import io.github.muntasimulhaque.hadith.ui.theme.uiSearchField

/** What Contents draws, handed from the app. */
data class BrowseUi(
    val collection: Collection = Collection.Bukhari,
    val book: Int? = null,
    val books: List<Book> = emptyList(),
    val chapters: List<Chapter> = emptyList(),
    val counts: Map<Collection, Int> = emptyMap(),
    val savedCount: Int = 0,
    val current: ChapterPlace? = null,
    val filter: String = "",
)

/** Every sentence Contents and Saved say, in one place. */
data class BrowseStrings(
    val title: String,
    val bukhari: String,
    val muslim: String,
    val saved: String,
    val filterHint: String,
    val clear: String,
    val close: String,
    val allBooks: String,
    val emptyFilter: String,
    val emptyFilterBody: String,
    val savedTitle: String,
    val savedEmptyTitle: String,
    val savedEmptyBody: String,
    val savedRemoved: String,
    val remove: String,
)

/**
 * Contents: the books, the chapters, and the kept hadith.
 *
 * The sheet opens on the book the reader stands in, with its chapters and the
 * current one marked. All books is one step back; the collection switch
 * changes the list, not the reading. A chapter tap opens its first narration.
 * The whole sheet is one lazy list, so a large text size scrolls the choices
 * and the chapters together instead of clipping the header (owner decision, 0.4). There is no other front door, and no home screen (owner decision, 0.1; 0.5).
 */
@Composable
fun BrowseSheet(
    ui: BrowseUi,
    strings: BrowseStrings,
    onCollection: (Collection) -> Unit,
    onFilter: (String) -> Unit,
    onBook: (Int?) -> Unit,
    onOpenSaved: () -> Unit,
    onOpenChapter: (Chapter) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalPalette.current
    val bookNames = remember(ui.books) { ui.books.associate { it.number to it.titleEn } }
    val selectedBook = remember(ui.books, ui.book) { ui.books.firstOrNull { it.number == ui.book } }
    val shownBooks = remember(ui.books, ui.filter, ui.book) {
        if (ui.book == null) filterBooks(ui.books, ui.filter) else emptyList()
    }
    val chaptersOfBook = remember(ui.chapters, ui.book) {
        ui.book?.let { number -> ui.chapters.filter { it.bookNumber == number } }.orEmpty()
    }
    val shownChapters = remember(chaptersOfBook, ui.filter, bookNames) {
        filterChapters(chaptersOfBook, bookNames, ui.filter)
    }
    val listState = rememberLazyListState()
    LaunchedEffect(ui.collection, ui.book, ui.current) {
        val target = if (ui.book == null) {
            val index = shownBooks.indexOfFirst { it.number == ui.current?.book }
            if (index >= 0) index + 2 else -1
        } else {
            val index = shownChapters.indexOfFirst { it.place == ui.current }
            if (index >= 0) index + 4 else -1
        }
        if (target >= 0) listState.scrollToItem(target)
    }
    AppSheet(
        title = strings.title,
        onDismiss = onDismiss,
        closeDescription = strings.close,
        full = true,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(bottom = 48.dp),
        ) {
            item(key = "collections") {
                Column(Modifier.selectableGroup()) {
                    ChoiceRow(
                        label = strings.bukhari,
                        selected = ui.collection == Collection.Bukhari,
                        onClick = { onCollection(Collection.Bukhari) },
                        trailing = pluralStringResource(
                            R.plurals.browse_hadith_count,
                            ui.counts[Collection.Bukhari] ?: 0,
                            ui.counts[Collection.Bukhari] ?: 0,
                        ),
                    )
                    ChoiceRow(
                        label = strings.muslim,
                        selected = ui.collection == Collection.Muslim,
                        onClick = { onCollection(Collection.Muslim) },
                        trailing = pluralStringResource(
                            R.plurals.browse_hadith_count,
                            ui.counts[Collection.Muslim] ?: 0,
                            ui.counts[Collection.Muslim] ?: 0,
                        ),
                    )
                    Hairline(Modifier.padding(vertical = 8.dp))
                    ActionRow(
                        label = strings.saved,
                        subtitle = pluralStringResource(R.plurals.browse_saved_count, ui.savedCount, ui.savedCount),
                        onClick = onOpenSaved,
                    )
                    Hairline()
                }
            }
            item(key = "filter") {
                FilterField(ui.filter, onFilter, strings)
            }
            if (ui.book == null) {
                if (shownBooks.isEmpty()) {
                    item(key = "empty") { EmptyNote(strings.emptyFilter, strings.emptyFilterBody) }
                } else {
                    items(shownBooks, key = { "b:" + it.number }) { book ->
                        BookRow(
                            book = book,
                            current = ui.current?.book == book.number,
                            onClick = { onBook(book.number) },
                        )
                    }
                }
            } else {
                item(key = "back") {
                    BackRow(strings.allBooks) { onBook(null) }
                }
                item(key = "book") {
                    BookMark(selectedBook)
                }
                if (shownChapters.isEmpty()) {
                    item(key = "empty") { EmptyNote(strings.emptyFilter, strings.emptyFilterBody) }
                } else {
                    items(shownChapters, key = { "c:" + it.bookNumber + ":" + it.chapterId }) { chapter ->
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

@Composable
private fun FilterField(filter: String, onFilter: (String) -> Unit, strings: BrowseStrings) {
    val palette = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .heightIn(min = 48.dp)
            .background(palette.background, RoundedCornerShape(24.dp))
            .border(1.dp, palette.controlOutline, RoundedCornerShape(24.dp))
            .padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlyphIcon(Glyph.Search, palette.muted, size = 18)
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f)) {
            BasicTextField(
                value = filter,
                onValueChange = onFilter,
                singleLine = true,
                textStyle = uiSearchField().copy(color = palette.ink),
                cursorBrush = SolidColor(palette.ink),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = strings.filterHint },
            )
            if (filter.isEmpty()) Text(strings.filterHint, style = uiSearchField(), color = palette.muted)
        }
        if (filter.isNotEmpty()) {
            GlyphButton(Glyph.Close, strings.clear, { onFilter("") })
        }
    }
}

@Composable
private fun BookRow(book: Book, current: Boolean, onClick: () -> Unit) {
    val palette = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (current) palette.rubricSelected else Color.Transparent, RoundedCornerShape(Space.buttonCorner))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            book.number.toString(),
            style = uiNumber(),
            color = palette.rubric,
            modifier = Modifier.width(32.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(
                book.titleEn,
                style = uiLabelMedium(),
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
        Text(
            pluralStringResource(R.plurals.browse_hadith_count, book.hadithCount, book.hadithCount),
            style = uiMuted(),
            color = palette.muted,
            maxLines = 1,
            modifier = Modifier.padding(start = 8.dp),
        )
        GlyphIcon(Glyph.ChevronRight, palette.muted, size = 18)
    }
}

@Composable
private fun BookMark(book: Book?) {
    val palette = LocalPalette.current
    if (book == null) return
    Column(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp)) {
        Hairline()
        if (book.titleAr.isNotBlank()) {
            Text(
                book.titleAr,
                style = uiListArabic().copy(textDirection = TextDirection.Rtl),
                color = palette.rubric,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            )
        }
        Text(
            book.titleEn,
            style = uiLabelMedium(),
            color = palette.ink,
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
        )
    }
}

@Composable
private fun BackRow(label: String, onClick: () -> Unit) {
    val palette = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlyphIcon(Glyph.ChevronLeft, palette.muted, size = 18)
        Spacer(Modifier.width(6.dp))
        Text(label, style = uiLabelMedium(), color = palette.ink)
    }
}

@Composable
private fun ChapterRow(chapter: Chapter, chosen: Boolean, onClick: () -> Unit) {
    val palette = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (chosen) palette.rubricSelected else Color.Transparent, RoundedCornerShape(Space.buttonCorner))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            val showArabic = !chapter.bareArabic && chapter.titleAr.isNotBlank()
            val showEnglish = !chapter.bareEnglish && chapter.titleEn.isNotBlank()
            if (!showArabic && !showEnglish) {
                Text(
                    stringResource(R.string.browse_chapter_fallback, chapter.number),
                    style = uiMuted(),
                    color = palette.muted,
                )
            }
            if (showArabic) {
                Text(
                    chapter.titleAr,
                    style = uiListArabic().copy(textDirection = TextDirection.Rtl),
                    color = palette.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (showEnglish) {
                Text(
                    chapter.titleEn,
                    style = uiMuted(),
                    color = palette.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        GlyphIcon(Glyph.ChevronRight, palette.muted, size = 18)
    }
}

/** A book is shown when every word of the filter starts a word of its names or number. */
fun filterBooks(books: List<Book>, filter: String): List<Book> {
    val words = Normalize.words(filter)
    if (words.isEmpty()) return books
    return books.filter { book ->
        val title = Normalize.words(book.titleEn + " " + book.titleAr + " " + book.number)
        words.all { term -> title.any { it.text.startsWith(term.text) } }
    }
}

/**
 * A chapter is shown when every word of the filter starts a word of the
 * book's name or either chapter title. The book's name is part of the door
 * the hint promises (owner decision, 0.4).
 */
fun filterChapters(chapters: List<Chapter>, bookNames: Map<Int, String>, filter: String): List<Chapter> {
    val words = Normalize.words(filter)
    if (words.isEmpty()) return chapters
    return chapters.filter { chapter ->
        val title = Normalize.words(
            (bookNames[chapter.bookNumber] ?: "") + " " + chapter.titleEn + " " + chapter.titleAr
        )
        words.all { term -> title.any { it.text.startsWith(term.text) } }
    }
}
