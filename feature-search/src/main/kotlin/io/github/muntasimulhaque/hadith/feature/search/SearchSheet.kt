package io.github.muntasimulhaque.hadith.feature.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.muntasimulhaque.hadith.core.Book
import io.github.muntasimulhaque.hadith.core.Chapter
import io.github.muntasimulhaque.hadith.core.Collection
import io.github.muntasimulhaque.hadith.core.Hadith
import io.github.muntasimulhaque.hadith.core.Reference
import io.github.muntasimulhaque.hadith.core.bareArabic
import io.github.muntasimulhaque.hadith.core.bareEnglish
import io.github.muntasimulhaque.hadith.data.SearchHit
import io.github.muntasimulhaque.hadith.ui.glyph.Glyph
import io.github.muntasimulhaque.hadith.ui.glyph.GlyphIcon
import io.github.muntasimulhaque.hadith.ui.kit.AppSheet
import io.github.muntasimulhaque.hadith.ui.kit.EmptyNote
import io.github.muntasimulhaque.hadith.ui.kit.GlyphButton
import io.github.muntasimulhaque.hadith.ui.kit.SectionHead
import io.github.muntasimulhaque.hadith.ui.kit.Snippet
import io.github.muntasimulhaque.hadith.ui.kit.TextButton
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.Space
import io.github.muntasimulhaque.hadith.ui.theme.uiLabelMedium
import io.github.muntasimulhaque.hadith.ui.theme.uiMuted
import io.github.muntasimulhaque.hadith.ui.theme.uiNumber
import io.github.muntasimulhaque.hadith.ui.theme.uiRowTitle
import io.github.muntasimulhaque.hadith.ui.theme.uiSearchField
import io.github.muntasimulhaque.hadith.ui.theme.uiSnippetArabic
import io.github.muntasimulhaque.hadith.ui.theme.uiSnippetEnglish

/** What the search sheet draws, handed from the app. */
data class SearchUi(
    val query: String = "",
    val filter: Collection? = null,
    val collections: List<Collection> = emptyList(),
    val books: List<Book> = emptyList(),
    val chapters: List<Chapter> = emptyList(),
    val results: List<SearchHit> = emptyList(),
    val jumps: List<Hadith> = emptyList(),
    val failed: Boolean = false,
    val ran: Boolean = false,
    val arabicQuery: Boolean = false,
    val latinQuery: Boolean = false,
    val collectionTitles: Map<Collection, String> = emptyMap(),
    val collectionShortTitles: Map<Collection, String> = emptyMap(),
    val bookTitles: Map<String, String> = emptyMap(),
) {
    val empty: Boolean get() = query.isBlank()
    val noMatches: Boolean get() = ran && !failed &&
        collections.isEmpty() && books.isEmpty() && chapters.isEmpty() &&
        results.isEmpty() && jumps.isEmpty()
}

/**
 * The search sheet: one field, one scope, and answers grouped by what they
 * are. A word, a book, a chapter, and a reference all land here; a result
 * shows the script the reader typed, so the list stays scannable (owner
 * decision, 0.6). A fresh search takes the focus once the sheet has arrived
 * above the keyboard, and the search answers as the reader types (owner
 * decision, 0.3). A return from a result does not take the keyboard: the
 * reader came back to the list, not to the field (owner decision, 0.8).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchSheet(
    ui: SearchUi,
    strings: SearchStrings,
    focusOnOpen: Boolean = true,
    onQuery: (String) -> Unit,
    onFilter: (Collection?) -> Unit,
    onOpen: (Reference) -> Unit,
    onOpenCollection: (Collection) -> Unit,
    onOpenBook: (Book) -> Unit,
    onOpenChapter: (Chapter) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalPalette.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }
    AppSheet(
        title = null,
        paneTitle = strings.title,
        onDismiss = onDismiss,
        closeDescription = strings.close,
        full = true,
        onExpanded = {
            if (focusOnOpen) {
                focus.requestFocus()
                keyboard?.show()
            }
        },
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .background(palette.background, RoundedCornerShape(28.dp))
                .border(1.dp, palette.controlOutline, RoundedCornerShape(28.dp))
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlyphIcon(Glyph.Search, palette.muted, size = 20)
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                BasicTextField(
                    value = ui.query,
                    onValueChange = onQuery,
                    singleLine = true,
                    textStyle = uiSearchField().copy(color = palette.ink),
                    cursorBrush = SolidColor(palette.ink),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focus)
                        .semantics { contentDescription = strings.hint },
                )
                if (ui.query.isEmpty()) {
                    Text(strings.hint, style = uiSearchField(), color = palette.muted)
                }
            }
            if (ui.query.isNotEmpty()) {
                GlyphButton(Glyph.Close, strings.clear, { onQuery("") })
            }
        }
        FlowRow(
            Modifier.fillMaxWidth().padding(top = 8.dp).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(strings.filterAll, ui.filter == null) { onFilter(null) }
            FilterChip(strings.bukhari, ui.filter == Collection.Bukhari) { onFilter(Collection.Bukhari) }
            FilterChip(strings.muslim, ui.filter == Collection.Muslim) { onFilter(Collection.Muslim) }
        }
        when {
            ui.empty -> EmptyState(Modifier.weight(1f)) {
                EmptyNote(strings.emptyTitle, strings.emptyBody, Modifier.padding(top = 16.dp))
                TextButton(strings.exampleReference, { onQuery(strings.exampleReference) }, Modifier.fillMaxWidth().padding(top = 12.dp))
                TextButton(strings.exampleWord, { onQuery(strings.exampleWord) }, Modifier.fillMaxWidth().padding(top = 8.dp))
                TextButton(strings.exampleBook, { onQuery(strings.exampleBook) }, Modifier.fillMaxWidth().padding(top = 8.dp))
            }
            ui.failed -> EmptyState(Modifier.weight(1f)) {
                EmptyNote(strings.failed, strings.failedBody)
                TextButton(strings.retry, onRetry, Modifier.padding(top = 8.dp))
            }
            ui.noMatches -> EmptyState(Modifier.weight(1f)) {
                EmptyNote(strings.noMatches, strings.noMatchHint, Modifier.padding(top = 16.dp))
            }
            else -> LazyColumn(
                Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
            ) {
                if (ui.collections.isNotEmpty()) {
                    item(key = "h:collections") { SectionHead(strings.groupCollections) }
                    items(ui.collections, key = { "col:" + it.id }) { collection ->
                        CollectionResultRow(
                            collection = collection,
                            title = ui.collectionTitles[collection] ?: collection.id,
                            onClick = { onOpenCollection(collection) },
                        )
                    }
                }
                if (ui.books.isNotEmpty()) {
                    item(key = "h:books") { SectionHead(strings.groupBooks) }
                    items(ui.books.take(TITLE_LIMIT), key = { "book:" + it.collection.id + ":" + it.number }) { book ->
                        BookResultRow(
                            book = book,
                            collection = ui.collectionShortTitles[book.collection] ?: "",
                            onClick = { onOpenBook(book) },
                        )
                    }
                }
                if (ui.chapters.isNotEmpty()) {
                    item(key = "h:chapters") { SectionHead(strings.groupChapters) }
                    items(ui.chapters.take(TITLE_LIMIT), key = { "ch:" + it.collection.id + ":" + it.bookNumber + ":" + it.chapterId }) { chapter ->
                        ChapterResultRow(
                            chapter = chapter,
                            collection = ui.collectionShortTitles[chapter.collection] ?: "",
                            book = ui.bookTitles[chapter.collection.id + ":" + chapter.bookNumber] ?: "",
                            arabic = ui.arabicQuery,
                            latin = ui.latinQuery,
                            onClick = { onOpenChapter(chapter) },
                        )
                    }
                }
                if (ui.jumps.isNotEmpty() || ui.results.isNotEmpty()) {
                    item(key = "h:hadith") { SectionHead(strings.groupHadith) }
                    items(ui.jumps, key = { "j:" + it.reference }) { hadith ->
                        JumpRow(hadith, ui, strings) { onOpen(hadith.reference) }
                    }
                    items(ui.results, key = { "r:" + it.reference }) { hit ->
                        ResultRow(hit, ui, strings) { onOpen(hit.reference) }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
    ) {
        content()
    }
}

@Composable
private fun FilterChip(text: String, chosen: Boolean, onClick: () -> Unit) {
    val palette = LocalPalette.current
    Box(
        Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(Space.controlCorner))
            .selectable(selected = chosen, role = Role.RadioButton, onClick = onClick)
            .semantics { selected = chosen },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .heightIn(min = 32.dp)
                .background(
                    if (chosen) palette.ink.copy(alpha = 0.08f) else Color.Transparent,
                    RoundedCornerShape(Space.controlCorner),
                )
                .border(1.dp, if (chosen) palette.ink else palette.controlOutline, RoundedCornerShape(Space.controlCorner))
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, style = uiLabelMedium(), color = if (chosen) palette.ink else palette.muted)
        }
    }
}

@Composable
private fun CollectionResultRow(collection: Collection, title: String, onClick: () -> Unit) {
    val palette = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = uiRowTitle(), color = palette.ink, modifier = Modifier.weight(1f))
        GlyphIcon(Glyph.ChevronRight, palette.muted, size = 18)
    }
}

@Composable
private fun BookResultRow(book: Book, collection: String, onClick: () -> Unit) {
    val palette = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(book.titleEn, style = uiRowTitle(), color = palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                collection + " · " + book.number,
                style = uiMuted(),
                color = palette.muted,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        GlyphIcon(Glyph.ChevronRight, palette.muted, size = 18)
    }
}

@Composable
private fun ChapterResultRow(
    chapter: Chapter,
    collection: String,
    book: String,
    arabic: Boolean,
    latin: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalPalette.current
    // One script, the one the reader typed: a title in both scripts doubled
    // the row and pushed the hadith out of sight (owner decision, 0.6).
    val showEnglish = latin && !chapter.bareEnglish && chapter.titleEn.isNotBlank()
    val showArabic = arabic && !chapter.bareArabic && chapter.titleAr.isNotBlank()
    Row(
        Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            if (showEnglish) {
                Text(chapter.titleEn, style = uiRowTitle(), color = palette.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (showArabic) {
                Text(
                    chapter.titleAr,
                    style = io.github.muntasimulhaque.hadith.ui.theme.uiListArabic().copy(textDirection = TextDirection.Rtl),
                    color = palette.readingInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = if (showEnglish) 2.dp else 0.dp),
                )
            }
            if (!showEnglish && !showArabic) {
                Text(stringResource(R.string.search_chapter_fallback, chapter.number), style = uiRowTitle(), color = palette.ink)
            }
            Text(
                listOfNotNull(collection.takeIf { it.isNotBlank() }, book.takeIf { it.isNotBlank() }).joinToString(" · "),
                style = uiMuted(),
                color = palette.muted,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        GlyphIcon(Glyph.ChevronRight, palette.muted, size = 18)
    }
}

@Composable
private fun JumpRow(hadith: Hadith, ui: SearchUi, strings: SearchStrings, onClick: () -> Unit) {
    val palette = LocalPalette.current
    val collection = ui.collectionShortTitles[hadith.reference.collection] ?: ""
    Row(
        Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            strings.goTo + " " + collection + " " + hadith.reference.number,
            style = uiRowTitle(),
            color = palette.ink,
            modifier = Modifier.weight(1f),
        )
        GlyphIcon(Glyph.ChevronRight, palette.muted, size = 18)
    }
}

@Composable
private fun ResultRow(hit: SearchHit, ui: SearchUi, strings: SearchStrings, onClick: () -> Unit) {
    val palette = LocalPalette.current
    val title = (ui.collectionShortTitles[hit.reference.collection] ?: "") + " " + hit.reference.number
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 10.dp),
    ) {
        Text(title, style = uiNumber(), color = palette.muted)
        if (hit.chapterTitleEn.isNotBlank()) {
            Text(
                hit.chapterTitleEn,
                style = uiMuted(),
                color = palette.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        if (ui.arabicQuery && hit.arabicRanges.isNotEmpty()) {
            Snippet(
                hit.arabic,
                hit.arabicRanges,
                uiSnippetArabic(),
                palette.readingInk,
                palette.tealFound,
                Modifier.padding(top = 6.dp),
                maxLines = 2,
                textDirection = TextDirection.Rtl,
            )
        }
        if (ui.latinQuery && hit.englishRanges.isNotEmpty()) {
            Snippet(
                hit.english,
                hit.englishRanges,
                uiSnippetEnglish(),
                palette.readingInk,
                palette.tealFound,
                Modifier.padding(top = 4.dp),
                maxLines = 2,
            )
        }
    }
}

/**
 * How many titles of one kind the sheet lists. A title match is a door, not a
 * result list: six books or chapters are enough to walk through, and more
 * would push the hadith the reader typed out of sight (owner decision, 0.6).
 */
private const val TITLE_LIMIT = 4

/** Every sentence the search sheet says, so the app hands them in one place. */
data class SearchStrings(
    val title: String,
    val hint: String,
    val clear: String,
    val close: String,
    val filterAll: String,
    val bukhari: String,
    val muslim: String,
    val emptyTitle: String,
    val emptyBody: String,
    val noMatches: String,
    val noMatchHint: String,
    val failed: String,
    val failedBody: String,
    val retry: String,
    val goTo: String,
    val groupCollections: String,
    val groupBooks: String,
    val groupChapters: String,
    val groupHadith: String,
    val exampleReference: String,
    val exampleWord: String,
    val exampleBook: String,
)
