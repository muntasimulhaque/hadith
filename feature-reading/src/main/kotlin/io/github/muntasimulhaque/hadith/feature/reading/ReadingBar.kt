package io.github.muntasimulhaque.hadith.feature.reading

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.muntasimulhaque.hadith.core.Collection
import io.github.muntasimulhaque.hadith.core.Hadith
import io.github.muntasimulhaque.hadith.ui.glyph.Glyph
import io.github.muntasimulhaque.hadith.ui.glyph.GlyphIcon
import io.github.muntasimulhaque.hadith.ui.kit.GlyphButton
import io.github.muntasimulhaque.hadith.ui.kit.Hairline
import io.github.muntasimulhaque.hadith.ui.kit.TextButton
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.Space
import io.github.muntasimulhaque.hadith.ui.theme.uiLabelMedium
import io.github.muntasimulhaque.hadith.ui.theme.uiMuted
import io.github.muntasimulhaque.hadith.ui.theme.uiNumber

/**
 * The running head: the collection on the leading edge, the book on the
 * trailing edge, and nothing that answers a touch.
 *
 * It is a guest. It appears while the chrome is shown and leaves when the
 * reader settles into the page. The chapter is in the page's own head; the
 * running head does not repeat a long title and truncate it (owner decision, 0.5).
 */
@Composable
fun ReadingRunningHead(
    collection: String,
    book: String?,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    Row(
        modifier
            .fillMaxWidth()
            .background(palette.background)
            .statusBarsPadding()
            .heightIn(min = Space.runningHead)
            .padding(horizontal = Space.page),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            collection,
            style = uiMuted(),
            color = palette.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (!book.isNullOrBlank()) {
            Text(
                book,
                style = uiMuted(),
                color = palette.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 12.dp),
            )
        }
    }
}

/**
 * The reading pill: Contents, Search, and the text settings, within one hand.
 *
 * It sits at the foot of the page with the page still visible above it. It
 * steps aside on a downward scroll and comes back on an upward one, so the
 * text keeps the screen (owner decision, 0.5).
 */
@Composable
fun ReadingPill(
    onContents: () -> Unit,
    onSearch: () -> Unit,
    onTextSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    val shape = RoundedCornerShape(Space.buttonCorner)
    Row(
        modifier
            .navigationBarsPadding()
            .padding(bottom = Space.pillLift)
            .heightIn(min = Space.pill)
            .background(palette.surface, shape)
            .border(1.dp, palette.outline, shape)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlyphButton(Glyph.Contents, stringResource(R.string.reading_contents), onContents)
        GlyphButton(Glyph.Search, stringResource(R.string.reading_search), onSearch)
        TextSizeButton(onTextSettings)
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

/**
 * The actions strip: the reference, the grade, and Copy, Share, and Save.
 *
 * It rises at the foot without a scrim, so the hadith stays the page's
 * subject. It is a strip, not a sheet; the reading is never dimmed to ask a
 * question (owner decision, 0.5).
 */
@Composable
fun HadithActions(
    hadith: Hadith,
    saved: Boolean,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    val collection = stringResource(
        if (hadith.reference.collection == Collection.Bukhari) R.string.collection_bukhari_short
        else R.string.collection_muslim_short
    )
    val reference = collection + " " + hadith.reference.number
    val grade = hadith.gradeEn ?: stringResource(R.string.grade_sahih)
    Column(
        modifier
            .fillMaxWidth()
            .background(palette.surface)
            .navigationBarsPadding(),
    ) {
        Hairline()
        Row(
            Modifier.fillMaxWidth().padding(start = Space.page, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(reference, style = uiNumber(), color = palette.rubric, maxLines = 1)
            Spacer(Modifier.width(8.dp))
            Text(grade, style = uiMuted(), color = palette.muted, maxLines = 1)
            Spacer(Modifier.weight(1f))
            GlyphButton(Glyph.Close, stringResource(R.string.action_close), onDismiss)
        }
        Row(
            Modifier.fillMaxWidth().padding(start = Space.page, end = Space.page, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TextButton(stringResource(R.string.action_copy), onCopy, Modifier.weight(1f))
            TextButton(stringResource(R.string.action_share), onShare, Modifier.weight(1f))
            TextButton(
                if (saved) stringResource(R.string.action_remove) else stringResource(R.string.action_save),
                onSave,
                Modifier.weight(1f),
            )
        }
    }
}

/** The one line that never leaves: how far into the book the reader stands. */
@Composable
fun ReadingProgress(progress: Float, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    val fraction = progress.coerceIn(0f, 1f)
    Box(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .height(Space.progress)
            .background(palette.outline)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f) },
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction)
                .height(Space.progress)
                .background(palette.rubric)
        )
    }
}
