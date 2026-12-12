package io.github.muntasimulhaque.hadith.feature.browse

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.muntasimulhaque.hadith.core.Collection
import io.github.muntasimulhaque.hadith.core.Hadith
import io.github.muntasimulhaque.hadith.core.Reference
import io.github.muntasimulhaque.hadith.core.paragraphs
import io.github.muntasimulhaque.hadith.ui.kit.EmptyNote
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.Space
import io.github.muntasimulhaque.hadith.ui.theme.runningHead
import io.github.muntasimulhaque.hadith.ui.theme.uiSnippetArabic
import io.github.muntasimulhaque.hadith.ui.theme.uiSnippetEnglish

/**
 * The reader's last places, newest first. A row names the hadith in one line,
 * the collection and the number as one citation, then the book, then gives the
 * first lines of the Arabic and, when the translation is on, the first line of
 * the English. The
 * text is a preview; the page is one tap away. The list carries the app's own
 * gap between rows, so twenty places read as twenty rows and not as one wall
 * of text. The current place wears the teal edge and tint
 * (owner decision, 1.0; 0.8; 0.7).
 */
@Composable
internal fun HistoryList(
    hadiths: List<Hadith>,
    strings: BrowseStrings,
    bookTitles: Map<String, String>,
    translation: Boolean,
    current: Reference?,
    onOpen: (Reference) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (hadiths.isEmpty()) {
        EmptyNote(strings.lastReadEmptyTitle, strings.lastReadEmptyBody, modifier)
        return
    }
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(Space.listGap),
    ) {
        items(hadiths, key = { it.reference.toString() }) { hadith ->
            HadithRow(
                hadith = hadith,
                strings = strings,
                bookTitles = bookTitles,
                translation = translation,
                current = hadith.reference == current,
                onOpen = onOpen,
            )
        }
    }
}

/**
 * The hadith the reader kept, newest first. The row is the same place row as
 * Last Read's. It carries no bookmark: the list is already the saved list,
 * and a filled bookmark there was a state symbol pretending to be a Remove
 * button. The way to unsave is on the hadith's own page, and Undo follows it
 * (owner decision, 0.8; 0.7; 0.3).
 */
@Composable
internal fun SavedList(
    hadiths: List<Hadith>,
    strings: BrowseStrings,
    bookTitles: Map<String, String>,
    translation: Boolean,
    onOpen: (Reference) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (hadiths.isEmpty()) {
        EmptyNote(strings.savedEmptyTitle, strings.savedEmptyBody, modifier)
        return
    }
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(Space.listGap),
    ) {
        items(hadiths, key = { it.reference.toString() }) { hadith ->
            HadithRow(
                hadith = hadith,
                strings = strings,
                bookTitles = bookTitles,
                translation = translation,
                current = false,
                onOpen = onOpen,
            )
        }
    }
}

/**
 * A place row: the collection and the number as one citation, then the book.
 * The citation stays whole; the book ellipsizes (owner decision, 1.4).
 */
@Composable
private fun HadithRow(
    hadith: Hadith,
    strings: BrowseStrings,
    bookTitles: Map<String, String>,
    translation: Boolean,
    current: Boolean,
    onOpen: (Reference) -> Unit,
) {
    val palette = LocalPalette.current
    val collection = if (hadith.reference.collection == Collection.Bukhari) strings.bukhari else strings.muslim
    val book = bookTitles[hadith.reference.collection.id + ":" + hadith.bookNumber]
    val citation = collection + " " + hadith.reference.number
    Row(
        Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clip(RoundedCornerShape(Space.buttonCorner))
            .background(if (current) palette.tealSelected else Color.Transparent)
            .clickable(role = Role.Button) { onOpen(hadith.reference) }
            .padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CurrentBar(current)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f).padding(vertical = 2.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    citation,
                    style = runningHead(),
                    color = palette.muted,
                    maxLines = 1,
                )
                if (!book.isNullOrBlank()) {
                    Text(
                        " · " + book,
                        style = runningHead(),
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
            }
            Text(
                preview(hadith.arabic),
                style = uiSnippetArabic().copy(textDirection = TextDirection.Rtl),
                color = palette.readingInk,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp),
            )
            if (translation && hadith.english.isNotBlank()) {
                Text(
                    preview(hadith.english),
                    style = uiSnippetEnglish(),
                    color = palette.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

/** The head of the first paragraph, cut at a word, never in the middle of one. */
private fun preview(text: String): String {
    val first = paragraphs(text).firstOrNull().orEmpty()
    if (first.length <= 240) return first
    val cut = first.take(240)
    val space = cut.lastIndexOf(' ')
    return (if (space > 0) cut.take(space) else cut) + "…"
}
