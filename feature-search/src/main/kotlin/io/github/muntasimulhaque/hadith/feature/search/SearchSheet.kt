package io.github.muntasimulhaque.hadith.feature.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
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
import io.github.muntasimulhaque.hadith.ui.theme.readingArabic
import io.github.muntasimulhaque.hadith.ui.theme.readingEnglish
import io.github.muntasimulhaque.hadith.ui.theme.uiLabel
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
    val bangla: Boolean = false,
    val step: Int = 3,
    val collectionTitles: Map<Collection, String> = emptyMap(),
) {
    val empty: Boolean get() = query.isBlank()
    val noMatches: Boolean get() = ran && !searching && !failed && results.isEmpty() && jumps.isEmpty()
}

/**
 * The search sheet: the field, the filter, and the results.
 *
 * The field takes the focus and the keyboard at once, and the search answers
 * as the reader types. A result names its reference and its chapter, shows the
 * snippet where the words fell, and opens the reading there (owner decision,
 * 0.1).
 */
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
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) { focus.requestFocus() }
    AppSheet(title = strings.title, onDismiss = onDismiss, full = true) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .background(palette.background, RoundedCornerShape(28.dp))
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
                    textStyle = uiLabel().copy(color = palette.ink),
                    cursorBrush = SolidColor(palette.ink),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
                if (ui.query.isEmpty()) {
                    Text(strings.hint, style = uiLabel(), color = palette.muted)
                }
            }
            if (ui.query.isNotEmpty()) {
                GlyphButton(Glyph.Close, strings.clear, { onQuery("") }, modifier = Modifier.size(32.dp))
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(strings.filterAll, ui.filter == null) { onFilter(null) }
            FilterChip(strings.bukhari, ui.filter == Collection.Bukhari) { onFilter(Collection.Bukhari) }
            FilterChip(strings.muslim, ui.filter == Collection.Muslim) { onFilter(Collection.Muslim) }
        }
        when {
            ui.empty -> EmptyNote(strings.emptyTitle, strings.emptyBody, Modifier.padding(top = 16.dp))
            ui.failed -> {
                EmptyNote(strings.failed, strings.failedBody)
                TextButton(strings.retry, onRetry, Modifier.padding(top = 8.dp))
            }
            ui.noMatches -> EmptyNote(strings.noMatches, strings.noMatchHint, Modifier.padding(top = 16.dp))
            ui.searching && ui.results.isEmpty() && ui.jumps.isEmpty() -> Text(
                strings.searching,
                style = uiMuted(),
                color = palette.muted,
                modifier = Modifier.padding(top = 24.dp),
            )
            else -> LazyColumn(
                Modifier.fillMaxWidth().heightIn(min = 200.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 48.dp),
            ) {
                items(ui.jumps, key = { "j:" + it.reference }) { hadith ->
                    JumpRow(hadith, ui.collectionTitles[hadith.reference.collection] ?: "", strings) { onOpen(hadith.reference) }
                }
                items(ui.results, key = { "r:" + it.reference }) { hit ->
                    ResultRow(hit, ui, strings) { onOpen(hit.reference) }
                }
            }
        }
    }
}

@Composable
private fun FilterChip(text: String, chosen: Boolean, onClick: () -> Unit) {
    val palette = LocalPalette.current
    Box(
        Modifier
            .height(32.dp)
            .background(
                if (chosen) palette.ink.copy(alpha = 0.08f) else androidx.compose.ui.graphics.Color.Transparent,
                RoundedCornerShape(16.dp),
            )
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = uiLabelMedium(), color = if (chosen) palette.ink else palette.muted)
    }
}

@Composable
private fun JumpRow(hadith: Hadith, collectionTitle: String, strings: SearchStrings, onClick: () -> Unit) {
    val palette = LocalPalette.current
    Column(
        Modifier
            .fillMaxWidth()
            .clickableRow(onClick)
            .padding(vertical = 10.dp),
    ) {
        Text(strings.goTo + " " + collectionTitle + " " + hadith.reference.number, style = uiLabelMedium(), color = palette.ink)
    }
    Hairline()
}

@Composable
private fun ResultRow(hit: SearchHit, ui: SearchUi, strings: SearchStrings, onClick: () -> Unit) {
    val palette = LocalPalette.current
    Column(
        Modifier
            .fillMaxWidth()
            .clickableRow(onClick)
            .padding(vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                (ui.collectionTitles[hit.reference.collection] ?: "") + " " + hit.reference.number,
                style = uiNumber(),
                color = palette.rubric,
            )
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
                readingArabic(ui.step),
                palette.readingInk,
                palette.rubricFound,
                Modifier.padding(top = 6.dp),
                maxLines = 2,
            )
        }
        if (ui.translation && hit.englishRanges.isNotEmpty()) {
            Snippet(
                hit.english,
                hit.englishRanges,
                readingEnglish(ui.step, bangla = ui.bangla),
                palette.readingInk,
                palette.rubricFound,
                Modifier.padding(top = 4.dp),
                maxLines = 2,
            )
        }
        val banglaText = hit.bangla
        if (banglaText != null && hit.banglaRanges.isNotEmpty()) {
            Snippet(
                banglaText,
                hit.banglaRanges,
                readingEnglish(ui.step, bangla = true),
                palette.readingInk,
                palette.rubricFound,
                Modifier.padding(top = 4.dp),
                maxLines = 2,
            )
        }
    }
    Hairline()
}

private fun Modifier.clickableRow(onClick: () -> Unit): Modifier =
    this.clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)

/** Every sentence the search sheet says, so the app hands them in one place. */
data class SearchStrings(
    val title: String,
    val hint: String,
    val clear: String,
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
