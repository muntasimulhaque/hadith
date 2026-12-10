package io.github.muntasimulhaque.hadith.feature.reading

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.muntasimulhaque.hadith.ui.glyph.Glyph
import io.github.muntasimulhaque.hadith.ui.kit.GlyphButton
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.Space
import io.github.muntasimulhaque.hadith.ui.theme.uiLabelMedium
import io.github.muntasimulhaque.hadith.ui.theme.uiMuted
import io.github.muntasimulhaque.hadith.ui.theme.uiNumber

/**
 * The page's head: the collection and the book, one centered line, with the
 * previous page on the left and the next on the right. The app turns left to
 * right; the Arabic inside the page stays right to left (owner decision, 0.6).
 *
 * It is a quiet line, not a bar. No rule separates it from the page.
 */
@Composable
fun ReadingHead(
    collection: String,
    book: String?,
    canPrevious: Boolean,
    canNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    val title = if (book.isNullOrBlank()) collection else collection + " · " + book
    Row(
        modifier
            .fillMaxWidth()
            .background(palette.background)
            .statusBarsPadding()
            .heightIn(min = Space.head)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlyphButton(
            Glyph.ChevronLeft,
            stringResource(R.string.reading_previous),
            onPrevious,
            enabled = canPrevious,
        )
        Text(
            title,
            style = uiMuted(),
            color = palette.muted,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        GlyphButton(
            Glyph.ChevronRight,
            stringResource(R.string.reading_next),
            onNext,
            enabled = canNext,
        )
    }
}

/** The folio: the hadith's number at the foot of the page, and nothing else. */
@Composable
fun ReadingFolio(collection: String, number: String?, modifier: Modifier = Modifier) {
    if (number.isNullOrBlank()) return
    val palette = LocalPalette.current
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = Space.folio)
            .padding(horizontal = Space.page),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            number,
            style = uiNumber(),
            color = palette.teal,
            modifier = Modifier.semantics {
                contentDescription = collection + " " + number
            },
        )
    }
}

/**
 * The page's foot: Contents, Search, the hadith's Save and Share, and the text
 * settings, fixed under the page so nothing covers the text. The acts wear
 * ink; the teal is the folio's alone (owner decision, 0.5; 0.6).
 */
@Composable
fun ReadingFoot(
    saved: Boolean,
    sharing: Boolean,
    onContents: () -> Unit,
    onSearch: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onTextSize: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    Row(
        modifier
            .fillMaxWidth()
            .background(palette.background)
            .navigationBarsPadding()
            .heightIn(min = Space.foot)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlyphButton(Glyph.Contents, stringResource(R.string.reading_contents), onContents)
        GlyphButton(Glyph.Search, stringResource(R.string.reading_search), onSearch)
        Spacer(Modifier.weight(1f))
        GlyphButton(
            Glyph.Bookmark,
            stringResource(R.string.action_save),
            onSave,
            filled = saved,
            state = stringResource(if (saved) R.string.action_saved else R.string.action_not_saved),
        )
        GlyphButton(
            Glyph.Share,
            stringResource(R.string.action_share),
            onShare,
            enabled = !sharing,
            state = if (sharing) stringResource(R.string.share_preparing) else null,
        )
        TextSizeButton(onTextSize)
    }
}

@Composable
private fun TextSizeButton(onClick: () -> Unit) {
    val palette = LocalPalette.current
    val description = stringResource(R.string.reading_text_settings)
    Box(
        Modifier
            .size(Space.icon)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            stringResource(R.string.reading_text_size_mark),
            style = uiLabelMedium().copy(fontSize = 18.sp),
            color = palette.ink,
        )
    }
}
