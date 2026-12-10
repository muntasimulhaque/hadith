package io.github.muntasimulhaque.hadith.feature.reading

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.muntasimulhaque.hadith.ui.glyph.Glyph
import io.github.muntasimulhaque.hadith.ui.kit.GlyphButton
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.Space

/**
 * The page's toolbar: Contents, Search, the hadith's Save and Share, and
 * Settings, fixed above the page. It holds no title; the page's own running
 * head says where the reader is. The acts wear ink, and the teal is the page's,
 * not a button's (owner decision, 0.7; 0.6).
 *
 * The acts are occasional, so they sit at the top; the page turn, which is the
 * reading's frequent gesture, sits at the foot where the thumb is (owner
 * decision, 0.7).
 */
@Composable
fun ReadingToolbar(
    saved: Boolean,
    onContents: () -> Unit,
    onSearch: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    Row(
        modifier
            .fillMaxWidth()
            .background(palette.background)
            .statusBarsPadding()
            .heightIn(min = Space.toolbar)
            .padding(horizontal = 8.dp),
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
        GlyphButton(Glyph.Share, stringResource(R.string.action_share), onShare)
        GlyphButton(Glyph.Settings, stringResource(R.string.reading_text_settings), onSettings)
    }
}

/**
 * The page's turn: the previous page at the left corner and the next at the
 * right, with nothing between them. The arrows are the single-pointer way to
 * turn, and the swipe stays. The targets are larger than the toolbar's because
 * this is the reading's frequent move; the glyphs are a little larger for the
 * same reason (owner decision, 0.7).
 */
@Composable
fun ReadingTurn(
    canPrevious: Boolean,
    canNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    Row(
        modifier
            .fillMaxWidth()
            .background(palette.background)
            .navigationBarsPadding()
            .heightIn(min = Space.turn)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlyphButton(
            Glyph.ChevronLeft,
            stringResource(R.string.reading_previous),
            onPrevious,
            enabled = canPrevious,
            target = Space.turn,
            glyphSize = 28,
        )
        GlyphButton(
            Glyph.ChevronRight,
            stringResource(R.string.reading_next),
            onNext,
            enabled = canNext,
            target = Space.turn,
            glyphSize = 28,
        )
    }
}
