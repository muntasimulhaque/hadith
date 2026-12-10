package io.github.muntasimulhaque.hadith.feature.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.muntasimulhaque.hadith.core.Collection
import io.github.muntasimulhaque.hadith.core.Hadith
import io.github.muntasimulhaque.hadith.core.Reference
import io.github.muntasimulhaque.hadith.data.SearchHit
import io.github.muntasimulhaque.hadith.ui.glyph.Glyph
import io.github.muntasimulhaque.hadith.ui.glyph.GlyphIcon
import io.github.muntasimulhaque.hadith.ui.kit.AppSheet
import io.github.muntasimulhaque.hadith.ui.kit.EmptyNote
import io.github.muntasimulhaque.hadith.ui.kit.GlyphButton
import io.github.muntasimulhaque.hadith.ui.kit.Hairline
import io.github.muntasimulhaque.hadith.ui.kit.Snippet
import io.github.muntasimulhaque.hadith.ui.kit.TextButton
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.Space
import io.github.muntasimulhaque.hadith.ui.theme.uiSnippetArabic
import io.github.muntasimulhaque.hadith.ui.theme.uiSnippetEnglish
import io.github.muntasimulhaque.hadith.ui.theme.uiSearchField
import io.github.muntasimulhaque.hadith.ui.theme.uiLabelMedium
import io.github.muntasimulhaque.hadith.ui.theme.uiMuted
import io.github.muntasimulhaque.hadith.ui.theme.uiNumber
import io.github.muntasimulhaque.hadith.ui.theme.uiTitle

/** What the search sheet draws, handed from the app. */
data class SearchUi(
    val query: String = "",
    val filter: Collection? = null,
    val results: List<SearchHit> = emptyList(),
    val jumps: List<Hadith> = emptyList(),
    val searching: Boolean = false,
    val failed: Boolean = false,
    val ran: Boolean = false,
    val translation: Boolean = true,
    val collectionTitles: Map<Collection, String> = emptyMap(),
    val collectionShortTitles: Map<Collection, String> = emptyMap(),
) {
    val empty: Boolean get() = query.isBlank()
    val noMatches: Boolean get() = ran && !searching && !failed && results.isEmpty() && jumps.isEmpty()
}

/**
 * The search sheet: the field, the filter, and the results.
 *
 * The field takes the focus once the sheet has arrived above the keyboard,
 * and the search answers as the reader types (owner decision, 0.3). A result
 * names its reference and its chapter, shows the snippet where the words
 * fell, and opens the reading there (owner decision, 0.1). The field carries
 * its name for TalkBack, the chips are one selectable group, and the empty
 * states scroll at large text (owner decision, 0.4).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchSheet(
    ui: SearchUi,
    strings: SearchStrings,
    onQuery: (String) -> Unit,
    onFilter: (Collection?) -> Unit,
    onOpen: (Reference) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalPalette.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }
    AppSheet(
        title = strings.title,
        onDismiss = onDismiss,
        closeDescription = strings.close,
        full = true,
        onExpanded = {
            focus.requestFocus()
            keyboard?.show()
        },
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .background(palette.background, RoundedCornerShape(28.dp))
                .border(1.dp, palette.controlOutline, RoundedCornerShape(28.dp))
                .padding(horizontal = 14.dp),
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
            Modifier.fillMaxWidth().padding(top = 12.dp).selectableGroup(),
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
            }
            ui.failed -> EmptyState(Modifier.weight(1f)) {
                EmptyNote(strings.failed, strings.failedBody)
                TextButton(strings.retry, onRetry, Modifier.padding(top = 8.dp))
            }
            ui.noMatches -> EmptyState(Modifier.weight(1f)) {
                EmptyNote(strings.noMatches, strings.noMatchHint, Modifier.padding(top = 16.dp))
            }
            ui.searching && ui.results.isEmpty() && ui.jumps.isEmpty() -> Text(
                strings.searching,
                style = uiMuted(),
                color = palette.muted,
                modifier = Modifier.padding(top = 24.dp),
            )
            else -> LazyColumn(
                Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(top = 8.dp, bottom = 48.dp),
            ) {
                items(ui.jumps, key = { "j:" + it.reference }) { hadith ->
                    JumpRow(hadith, ui.collectionShortTitles[hadith.reference.collection] ?: ui.collectionTitles[hadith.reference.collection] ?: "", strings) { onOpen(hadith.reference) }
                }
                items(ui.results, key = { "r:" + it.reference }) { hit ->
                    ResultRow(hit, ui, strings) { onOpen(hit.reference) }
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
    // The face is 32 dp; the touch box around it is the full 48 dp the
    // guidelines ask for, so the chip is easy to hit and easy to see (0.3).
    Box(
        Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .selectable(selected = chosen, role = Role.RadioButton, onClick = onClick)
            .semantics { selected = chosen },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .heightIn(min = 32.dp)
                .background(
                    if (chosen) palette.ink.copy(alpha = 0.08f) else Color.Transparent,
                    RoundedCornerShape(16.dp),
                )
                .border(1.dp, if (chosen) palette.ink else palette.controlOutline, RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, style = uiLabelMedium(), color = if (chosen) palette.ink else palette.muted)
        }
    }
}

@Composable
private fun JumpRow(hadith: Hadith, collectionTitle: String, strings: SearchStrings, onClick: () -> Unit) {
    val palette = LocalPalette.current
    Column(
        Modifier
            .fillMaxWidth()
            .clickableRow(onClick)
            .padding(vertical = 14.dp),
    ) {
        Text(strings.goTo + " " + collectionTitle + " " + hadith.reference.number, style = uiLabelMedium(), color = palette.ink)
    }
    Hairline()
}

@Composable
private fun ResultRow(hit: SearchHit, ui: SearchUi, strings: SearchStrings, onClick: () -> Unit) {
    val palette = LocalPalette.current
    val title = (ui.collectionShortTitles[hit.reference.collection] ?: ui.collectionTitles[hit.reference.collection] ?: "") + " " + hit.reference.number
    Box(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = uiNumber(), color = palette.rubric)
                Spacer(Modifier.weight(1f))
            }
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
            if (hit.arabicRanges.isNotEmpty()) {
                Snippet(
                    hit.arabic,
                    hit.arabicRanges,
                    uiSnippetArabic(),
                    palette.readingInk,
                    palette.rubricFound,
                    Modifier.padding(top = 6.dp),
                    maxLines = 2,
                    textDirection = TextDirection.Rtl,
                )
            }
            if (ui.translation && hit.englishRanges.isNotEmpty()) {
                Snippet(
                    hit.english,
                    hit.englishRanges,
                    uiSnippetEnglish(),
                    palette.readingInk,
                    palette.rubricFound,
                    Modifier.padding(top = 4.dp),
                    maxLines = 2,
                )
            }
        }
        Box(
            Modifier
                .matchParentSize()
                .clickableRow(onClick)
                .semantics { contentDescription = strings.goTo + " " + title },
        )
    }
    Hairline()
}

private fun Modifier.clickableRow(onClick: () -> Unit): Modifier =
    this.clickable(role = Role.Button, onClick = onClick)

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
    val searching: String,
    val noMatches: String,
    val noMatchHint: String,
    val failed: String,
    val failedBody: String,
    val retry: String,
    val goTo: String,
)
