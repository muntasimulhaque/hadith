package io.github.muntasimulhaque.hadith.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.muntasimulhaque.hadith.ui.glyph.Glyph
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.Space
import io.github.muntasimulhaque.hadith.ui.theme.uiTitle

/**
 * The app's one sheet: the page's surface, a 28 dp corner, a visible handle,
 * a close door, and the sheet's own name. Its title is the pane's title for
 * TalkBack (owner decision, 0.1). The sheet rises above the keyboard and
 * tells its content when it has arrived, so a field can take the focus then
 * (owner decision, 0.3). A sheet whose body can grow scrolls itself; a sheet
 * that owns a list leaves the list to scroll (owner decision, 0.4).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSheet(
    title: String?,
    onDismiss: () -> Unit,
    closeDescription: String? = null,
    full: Boolean = false,
    scrim: Color? = null,
    onExpanded: () -> Unit = {},
    scroll: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalPalette.current
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = full)
    val scrollState = rememberScrollState()
    LaunchedEffect(state.currentValue) {
        if (state.currentValue == SheetValue.Expanded) onExpanded()
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = palette.surface,
        contentColor = palette.ink,
        scrimColor = scrim ?: palette.scrim,
        shape = RoundedCornerShape(topStart = Space.sheetCorner, topEnd = Space.sheetCorner),
        dragHandle = {
            Box(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .background(palette.controlOutline, RoundedCornerShape(2.dp))
                )
            }
        },
        contentWindowInsets = { WindowInsets.safeDrawing.union(WindowInsets.ime) },
    ) {
        val body = if (scroll) Modifier.verticalScroll(scrollState) else Modifier
        Column(
            Modifier
                .fillMaxWidth()
                .then(body)
                .padding(horizontal = Space.page),
            verticalArrangement = Arrangement.Top,
        ) {
            if (title != null || closeDescription != null) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (title != null) {
                        Text(
                            title,
                            style = uiTitle(),
                            color = palette.ink,
                            modifier = Modifier
                                .weight(1f)
                                .padding(bottom = 8.dp)
                                .semantics { paneTitle = title },
                        )
                    } else {
                        Box(Modifier.weight(1f))
                    }
                    if (closeDescription != null) {
                        GlyphButton(Glyph.Close, closeDescription, onDismiss)
                    }
                }
            }
            content()
        }
    }
}
