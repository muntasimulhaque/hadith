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
import io.github.muntasimulhaque.hadith.ui.glyph.Glyph
import io.github.muntasimulhaque.hadith.ui.kit.AppSheet
import io.github.muntasimulhaque.hadith.ui.kit.EmptyNote
import io.github.muntasimulhaque.hadith.ui.kit.GlyphButton
import io.github.muntasimulhaque.hadith.ui.kit.Hairline
import io.github.muntasimulhaque.hadith.ui.kit.TextButton
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.readingArabic
import io.github.muntasimulhaque.hadith.ui.theme.readingEnglish
import io.github.muntasimulhaque.hadith.ui.theme.uiMuted
import io.github.muntasimulhaque.hadith.ui.theme.uiNumber

/**
 * Saved: the hadith the reader kept, newest first. A tap opens it; the
 * bookmark at its side removes it, so nothing hides in a long press (owner
 * decision, 0.3; 0.1 removed it by a long press). A removal leaves an undo
 * door in the sheet itself, above any snackbar the sheet would cover (0.4).
 */
@Composable
fun SavedSheet(
    hadiths: List<Hadith>,
    strings: BrowseStrings,
    collectionTitles: Map<io.github.muntasimulhaque.hadith.core.Collection, String>,
    translation: Boolean,
    step: Int,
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
        full = true,
    ) {
        if (hadiths.isEmpty()) {
            EmptyNote(strings.savedEmptyTitle, strings.savedEmptyBody)
        } else {
            LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                items(hadiths, key = { it.reference.toString() }) { hadith ->
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            Modifier
                                .weight(1f)
                                .clickable(role = Role.Button) { onOpen(hadith.reference) }
                                .padding(vertical = 12.dp),
                        ) {
                            Text(
                                (collectionTitles[hadith.reference.collection] ?: "") + " " + hadith.reference.number,
                                style = uiNumber(),
                                color = palette.rubric,
                            )
                            Text(
                                hadith.arabic.take(160),
                                style = readingArabic(step).copy(textDirection = TextDirection.Rtl),
                                color = palette.readingInk,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                            if (translation && hadith.english.isNotBlank()) {
                                Text(
                                    hadith.english.take(160),
                                    style = readingEnglish(step),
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
                    Hairline()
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
