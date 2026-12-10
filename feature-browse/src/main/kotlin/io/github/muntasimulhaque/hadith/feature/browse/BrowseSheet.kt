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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.muntasimulhaque.hadith.core.Book
import io.github.muntasimulhaque.hadith.core.Chapter
import io.github.muntasimulhaque.hadith.core.ChapterPlace
import io.github.muntasimulhaque.hadith.core.Collection
import io.github.muntasimulhaque.hadith.core.Reference
import io.github.muntasimulhaque.hadith.core.bareArabic
import io.github.muntasimulhaque.hadith.core.bareEnglish
import io.github.muntasimulhaque.hadith.core.place
import io.github.muntasimulhaque.hadith.ui.glyph.Glyph
import io.github.muntasimulhaque.hadith.ui.glyph.GlyphIcon
import io.github.muntasimulhaque.hadith.ui.kit.ActionRow
import io.github.muntasimulhaque.hadith.ui.kit.AppSheet
import io.github.muntasimulhaque.hadith.ui.kit.GlyphButton
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.Space
import io.github.muntasimulhaque.hadith.ui.theme.uiLabelMedium
import io.github.muntasimulhaque.hadith.ui.theme.uiListArabic
import io.github.muntasimulhaque.hadith.ui.theme.uiMuted
import io.github.muntasimulhaque.hadith.ui.theme.uiNumber
import io.github.muntasimulhaque.hadith.ui.theme.uiRowTitle

/** The three levels Contents walks: the library, a collection's books, a book's chapters. */
enum class BrowseLevel { Root, Books, Chapters }

/** What Contents draws, handed from the app. */
data class BrowseUi(
    val level: BrowseLevel = BrowseLevel.Root,
    val collection: Collection = Collection.Bukhari,
    val book: Int? = null,
    val books: List<Book> = emptyList(),
    val chapters: List<Chapter> = emptyList(),
    val counts: Map<Collection, Int> = emptyMap(),
    val bookCounts: Map<Collection, Int> = emptyMap(),
    val savedCount: Int = 0,
    val current: ChapterPlace? = null,
    val currentReference: Reference? = null,
    val currentBookTitle: String = "",
)

/** Every sentence Contents and Saved say, in one place. */
data class BrowseStrings(
    val title: String,
    val bukhari: String,
    val muslim: String,
    val bukhariArabic: String,
    val muslimArabic: String,
    val saved: String,
    val close: String,
    val back: String,
    val search: String,
    val continueReading: String,
    val emptyTitle: String,
    val emptyBody: String,
    val savedTitle: String,
    val savedEmptyTitle: String,
    val savedEmptyBody: String,
    val savedRemoved: String,
    val remove: String,
)

/**
 * Contents: the library, a collection's books, and a book's chapters, one
 * level at a time. The root is always the root; the current book and chapter
 * are marked, never used as the opening level. A row with a chevron is a door;
 * a radio button is a choice, and this sheet makes no choices (owner decision, 0.6). There is no filter; the one search lives in the Search sheet.
 *
 * The current row wears a 2 dp teal edge and a light tint, not a full card.
 * No rule separates the rows (owner decision, 0.6). The sheet's back chevron
 * walks one level up; the handle and Back close it.
 */
@Composable
fun BrowseSheet(
    ui: BrowseUi,
    strings: BrowseStrings,
    onCollection: (Collection) -> Unit,
    onBook: (Int?) -> Unit,
    onBack: () -> Unit,
    onOpenSaved: () -> Unit,
    onOpenChapter: (Chapter) -> Unit,
    onSearch: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalPalette.current
    val selectedBook = remember(ui.books, ui.book) { ui.books.firstOrNull { it.number == ui.book } }
    val title = when (ui.level) {
        BrowseLevel.Root -> strings.title
        BrowseLevel.Books -> if (ui.collection == Collection.Muslim) strings.muslim else strings.bukhari
        BrowseLevel.Chapters -> selectedBook?.titleEn ?: strings.title
    }
    val chapters = remember(ui.chapters, ui.book) {
        ui.book?.let { number -> ui.chapters.filter { it.bookNumber == number } }.orEmpty()
    }
    val listState = rememberLazyListState()
    LaunchedEffect(ui.level, ui.book, ui.current, ui.books, ui.chapters) {
        val target = when (ui.level) {
            BrowseLevel.Root -> -1
            BrowseLevel.Books -> ui.books.indexOfFirst { it.number == ui.current?.book }
            BrowseLevel.Chapters -> chapters.indexOfFirst { it.place == ui.current }
        }
        if (target >= 0) listState.scrollToItem(target)
    }
    AppSheet(
        title = title,
        onDismiss = onDismiss,
        closeDescription = strings.close,
        backDescription = strings.back,
        onBack = if (ui.level == BrowseLevel.Root) null else onBack,
        trailing = {
            GlyphButton(Glyph.Search, strings.search, onSearch)
        },
        full = true,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(bottom = 48.dp),
        ) {
            when (ui.level) {
                BrowseLevel.Root -> {
                    item(key = "continue") {
                        ContinueRow(ui, strings, onDismiss)
                    }
                    item(key = "bukhari") {
                        CollectionRow(
                            title = strings.bukhari,
                            arabic = strings.bukhariArabic,
                            count = ui.counts[Collection.Bukhari] ?: 0,
                            bookCount = ui.bookCounts[Collection.Bukhari] ?: 0,
                            current = ui.currentReference?.collection == Collection.Bukhari,
                            onClick = { onCollection(Collection.Bukhari) },
                        )
                    }
                    item(key = "muslim") {
                        CollectionRow(
                            title = strings.muslim,
                            arabic = strings.muslimArabic,
                            count = ui.counts[Collection.Muslim] ?: 0,
                            bookCount = ui.bookCounts[Collection.Muslim] ?: 0,
                            current = ui.currentReference?.collection == Collection.Muslim,
                            onClick = { onCollection(Collection.Muslim) },
                        )
                    }
                    item(key = "saved") {
                        SavedRow(strings, ui.savedCount, onOpenSaved)
                    }
                }
                BrowseLevel.Books -> {
                    if (ui.books.isEmpty()) {
                        item(key = "empty") { EmptyRow(strings.emptyTitle, strings.emptyBody) }
                    } else {
                        items(ui.books, key = { "b:" + it.number }) { book ->
                            BookRow(
                                book = book,
                                current = ui.current?.book == book.number,
                                onClick = { onBook(book.number) },
                            )
                        }
                    }
                }
                BrowseLevel.Chapters -> {
                    if (chapters.isEmpty()) {
                        item(key = "empty") { EmptyRow(strings.emptyTitle, strings.emptyBody) }
                    } else {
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

@Composable
private fun ContinueRow(ui: BrowseUi, strings: BrowseStrings, onContinue: () -> Unit) {
    val collection = when (ui.currentReference?.collection) {
        Collection.Bukhari -> strings.bukhari
        Collection.Muslim -> strings.muslim
        null -> null
    }
    val location = listOfNotNull(
        collection,
        ui.currentBookTitle.takeIf { it.isNotBlank() },
        ui.currentReference?.number,
    ).joinToString(" · ")
    ActionRow(
        label = strings.continueReading,
        subtitle = location.takeIf { it.isNotBlank() },
        onClick = onContinue,
    )
}

@Composable
private fun CollectionRow(
    title: String,
    arabic: String,
    count: Int,
    bookCount: Int,
    current: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 72.dp)
            .background(if (current) palette.tealSelected else Color.Transparent, RoundedCornerShape(Space.buttonCorner))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 8.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CurrentBar(current)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = uiRowTitle(),
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                arabic,
                style = uiListArabic().copy(textDirection = TextDirection.Rtl),
                color = palette.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 1.dp),
            )
            Text(
                pluralStringResource(R.plurals.browse_book_count, bookCount, bookCount) + " · " +
                    pluralStringResource(R.plurals.browse_hadith_count, count, count),
                style = uiMuted(),
                color = palette.muted,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        GlyphIcon(Glyph.ChevronRight, palette.muted, size = 18)
    }
}

@Composable
private fun SavedRow(strings: BrowseStrings, count: Int, onClick: () -> Unit) {
    val palette = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(strings.saved, style = uiRowTitle(), color = palette.ink)
            Text(
                pluralStringResource(R.plurals.browse_saved_count, count, count),
                style = uiMuted(),
                color = palette.muted,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        GlyphIcon(Glyph.ChevronRight, palette.muted, size = 18)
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
private fun CurrentBar(current: Boolean) {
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

@Composable
private fun EmptyRow(title: String, body: String) {
    val palette = LocalPalette.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 32.dp)) {
        Text(title, style = uiRowTitle(), color = palette.ink)
        Text(body, style = uiLabelMedium(), color = palette.muted, modifier = Modifier.padding(top = 4.dp))
    }
}
