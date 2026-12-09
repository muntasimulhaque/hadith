package io.github.muntasimulhaque.hadith.feature.browse

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.Role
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
import io.github.muntasimulhaque.hadith.ui.kit.Hairline
import io.github.muntasimulhaque.hadith.ui.kit.SectionHead
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.Space
import io.github.muntasimulhaque.hadith.ui.theme.chapterArabic
import io.github.muntasimulhaque.hadith.ui.theme.uiLabel
import io.github.muntasimulhaque.hadith.ui.theme.uiLabelMedium
import io.github.muntasimulhaque.hadith.ui.theme.uiMuted

/** What Browse draws, handed from the app. */
data class BrowseUi(
    val collection: Collection = Collection.Bukhari,
    val books: List<Book> = emptyList(),
    val chapters: List<Chapter> = emptyList(),
    val counts: Map<Collection, Int> = emptyMap(),
    val savedCount: Int = 0,
    val current: ChapterPlace? = null,
    val filter: String = "",
    val step: Int = 3,
)

/** Every sentence Browse and Saved say, in one place. */
data class BrowseStrings(
    val title: String,
    val bukhari: String,
    val muslim: String,
    val saved: String,
    val filterHint: String,
    val bookHead: String,
    val emptyFilter: String,
    val emptyFilterBody: String,
    val savedTitle: String,
    val savedEmptyTitle: String,
    val savedEmptyBody: String,
    val savedRemoved: String,
    val remove: String,
)

/**
 * Browse: the book, the kept hadith, and the author's chapters.
 *
 * The chapter the reader stands in wears the chosen wash; a tap opens that
 * chapter's first hadith. There is no other front door, and no home screen
 * (owner decision, 0.1).
 */
@Composable
fun BrowseSheet(
    ui: BrowseUi,
    strings: BrowseStrings,
    onCollection: (Collection) -> Unit,
    onFilter: (String) -> Unit,
    onOpenSaved: () -> Unit,
    onOpenChapter: (Chapter) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalPalette.current
    AppSheet(title = strings.title, onDismiss = onDismiss, full = true) {
        ChoiceRow(
            label = strings.bukhari,
            selected = ui.collection == Collection.Bukhari,
            onClick = { onCollection(Collection.Bukhari) },
            trailing = pluralStringResource(R.plurals.browse_hadith_count, ui.counts[Collection.Bukhari] ?: 0, ui.counts[Collection.Bukhari] ?: 0),
        )
        ChoiceRow(
            label = strings.muslim,
            selected = ui.collection == Collection.Muslim,
            onClick = { onCollection(Collection.Muslim) },
            trailing = pluralStringResource(R.plurals.browse_hadith_count, ui.counts[Collection.Muslim] ?: 0, ui.counts[Collection.Muslim] ?: 0),
        )
        Hairline(Modifier.padding(vertical = 8.dp))
        ActionRow(
            label = strings.saved,
            subtitle = pluralStringResource(R.plurals.browse_saved_count, ui.savedCount, ui.savedCount),
            onClick = onOpenSaved,
        )
        Hairline()
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .heightIn(min = 44.dp)
                .background(palette.background, RoundedCornerShape(22.dp))
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlyphIcon(Glyph.Search, palette.muted, size = 18)
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) {
                BasicTextField(
                    value = ui.filter,
                    onValueChange = onFilter,
                    singleLine = true,
                    textStyle = uiLabel().copy(color = palette.ink),
                    cursorBrush = SolidColor(palette.ink),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (ui.filter.isEmpty()) Text(strings.filterHint, style = uiLabel(), color = palette.muted)
            }
        }
        val shown = remember(ui.chapters, ui.filter) { filterChapters(ui.chapters, ui.filter) }
        if (shown.isEmpty()) {
            EmptyNote(strings.emptyFilter, strings.emptyFilterBody)
        } else {
            LazyColumn(Modifier.fillMaxWidth().heightIn(min = 240.dp), contentPadding = PaddingValues(bottom = 48.dp)) {
                var lastBook = -1
                for (chapter in shown) {
                    if (chapter.bookNumber != lastBook) {
                        lastBook = chapter.bookNumber
                        item(key = "b:" + chapter.bookNumber) {
                            val book = ui.books.firstOrNull { it.number == chapter.bookNumber }
                            SectionHead(
                                String.format(strings.bookHead, chapter.bookNumber, book?.titleEn ?: ""),
                            )
                        }
                    }
                    item(key = "c:" + chapter.bookNumber + ":" + chapter.chapterId) {
                        ChapterRow(chapter, ui, strings, onOpenChapter)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChapterRow(chapter: Chapter, ui: BrowseUi, strings: BrowseStrings, onOpen: (Chapter) -> Unit) {
    val palette = LocalPalette.current
    val chosen = chapter.place == ui.current
    Column(
        Modifier
            .fillMaxWidth()
            .background(if (chosen) palette.rubricSelected else Color.Transparent, RoundedCornerShape(Space.buttonCorner))
            .clickable(role = Role.Button, onClick = { onOpen(chapter) })
            .padding(horizontal = 10.dp, vertical = 10.dp),
    ) {
        val showArabic = !chapter.bareArabic && chapter.titleAr.isNotBlank()
        val showEnglish = !chapter.bareEnglish && chapter.titleEn.isNotBlank()
        if (!showArabic && !showEnglish) {
            // The source left this chapter untitled in both tongues. The row
            // still opens it; it just does not print a bare bab (0.3).
            Text(
                androidx.compose.ui.res.stringResource(R.string.browse_chapter_fallback, chapter.number),
                style = uiMuted(),
                color = palette.muted,
            )
        }
        if (showArabic) {
            Text(
                chapter.titleAr,
                style = chapterArabic(ui.step).copy(textDirection = TextDirection.Rtl),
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
}

/** A chapter is shown when every word of the filter starts a word of either title. */
fun filterChapters(chapters: List<Chapter>, filter: String): List<Chapter> {
    val words = Normalize.words(filter)
    if (words.isEmpty()) return chapters
    return chapters.filter { chapter ->
        val title = Normalize.words(chapter.titleEn + " " + chapter.titleAr)
        words.all { term -> title.any { it.text.startsWith(term.text) } }
    }
}
