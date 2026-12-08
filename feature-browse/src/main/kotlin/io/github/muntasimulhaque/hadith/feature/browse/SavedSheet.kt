package io.github.muntasimulhaque.hadith.feature.browse

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.muntasimulhaque.hadith.core.Hadith
import io.github.muntasimulhaque.hadith.core.Reference
import io.github.muntasimulhaque.hadith.ui.kit.AppSheet
import io.github.muntasimulhaque.hadith.ui.kit.EmptyNote
import io.github.muntasimulhaque.hadith.ui.kit.Hairline
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.readingArabic
import io.github.muntasimulhaque.hadith.ui.theme.readingEnglish
import io.github.muntasimulhaque.hadith.ui.theme.uiMuted
import io.github.muntasimulhaque.hadith.ui.theme.uiNumber

/**
 * Saved: the hadith the reader kept, newest first. A tap opens it; a long
 * press removes it, with a sentence to say so (owner decision, 0.1).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SavedSheet(
    hadiths: List<Hadith>,
    strings: BrowseStrings,
    collectionTitles: Map<io.github.muntasimulhaque.hadith.core.Collection, String>,
    translation: Boolean,
    bangla: Boolean,
    step: Int,
    onOpen: (Reference) -> Unit,
    onRemove: (Reference) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalPalette.current
    AppSheet(title = strings.savedTitle, onDismiss = onDismiss, full = true) {
        if (hadiths.isEmpty()) {
            EmptyNote(strings.savedEmptyTitle, strings.savedEmptyBody)
        } else {
            LazyColumn(Modifier.fillMaxWidth().heightIn(min = 240.dp)) {
                items(hadiths, key = { it.reference.toString() }) { hadith ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = { onOpen(hadith.reference) },
                                onLongClick = { onRemove(hadith.reference) },
                            )
                            .padding(vertical = 12.dp),
                    ) {
                        Text(
                            (collectionTitles[hadith.reference.collection] ?: "") + " " + hadith.reference.number,
                            style = uiNumber(),
                            color = palette.rubric,
                        )
                        Text(
                            hadith.arabic.take(120),
                            style = readingArabic(step),
                            color = palette.readingInk,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        if (translation && hadith.english.isNotBlank()) {
                            Text(
                                hadith.english.take(120),
                                style = readingEnglish(step, bangla = bangla),
                                color = palette.muted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                    Hairline()
                }
            }
        }
    }
}
