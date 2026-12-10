package io.github.muntasimulhaque.hadith.feature.browse

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.muntasimulhaque.hadith.core.Hadith
import io.github.muntasimulhaque.hadith.core.Reference
import io.github.muntasimulhaque.hadith.core.paragraphs
import io.github.muntasimulhaque.hadith.ui.glyph.Glyph
import io.github.muntasimulhaque.hadith.ui.kit.AppSheet
import io.github.muntasimulhaque.hadith.ui.kit.EmptyNote
import io.github.muntasimulhaque.hadith.ui.kit.GlyphButton
import io.github.muntasimulhaque.hadith.ui.kit.TextButton
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.uiMuted
import io.github.muntasimulhaque.hadith.ui.theme.uiNumber
import io.github.muntasimulhaque.hadith.ui.theme.uiSnippetArabic
import io.github.muntasimulhaque.hadith.ui.theme.uiSnippetEnglish

/**
 * Saved: the hadith the reader kept, newest first. A tap opens the page; the
 * bookmark at its side removes it, so nothing hides in a long press (owner
 * decision, 0.3; 0.1 removed it by a long press). A removal leaves an undo
 * door in the sheet itself, above any snackbar the sheet would cover (0.4).
 *
 * No rule separates the rows; space does. The sheet has no close cross: the
 * handle and Back return to Contents (owner decision, 0.6).
 */
@Composable
fun SavedSheet(
    hadiths: List<Hadith>,
    strings: BrowseStrings,
    collectionTitles: Map<io.github.muntasimulhaque.hadith.core.Collection, String>,
    translation: Boolean,
    undoVisible: Boolean,
    undoLabel: String,
    onUndo: () -> Unit,
    onOpen: (Reference) -> Unit,
    onRemove: (Reference) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalPalette.current
    AppSheet(
        title = strings.savedTitle,
        onDismiss = onDismiss,
        closeDescription = strings.close,
        backDescription = strings.back,
        onBack = onDismiss,
        full = true,
    ) {
        if (hadiths.isEmpty()) {
            EmptyNote(strings.savedEmptyTitle, strings.savedEmptyBody)
        } else {
            LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                items(hadiths, key = { it.reference.toString() }) { hadith ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            Modifier
                                .weight(1f)
                                .clickable(role = Role.Button) { onOpen(hadith.reference) }
                                .padding(vertical = 8.dp),
                        ) {
                            Text(
                                (collectionTitles[hadith.reference.collection] ?: "") + " " + hadith.reference.number,
                                style = uiNumber(),
                                color = palette.teal,
                            )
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
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                        }
                        GlyphButton(
                            Glyph.Bookmark,
                            strings.remove,
                            { onRemove(hadith.reference) },
                            filled = true,
                        )
                    }
                }
            }
        }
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
}

/** The head of the first paragraph, cut at a word, never in the middle of one. */
private fun preview(text: String): String {
    val first = paragraphs(text).firstOrNull().orEmpty()
    if (first.length <= 240) return first
    val cut = first.take(240)
    val space = cut.lastIndexOf(' ')
    return (if (space > 0) cut.take(space) else cut) + "…"
}
