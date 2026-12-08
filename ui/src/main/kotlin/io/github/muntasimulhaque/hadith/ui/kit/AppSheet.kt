package io.github.muntasimulhaque.hadith.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.Space
import io.github.muntasimulhaque.hadith.ui.theme.uiTitle

/**
 * The app's one sheet: the page's surface, a 28 dp corner, the handle, and the
 * sheet's own name. Its title is the pane's title for TalkBack (owner
 * decision, 0.1).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSheet(
    title: String?,
    onDismiss: () -> Unit,
    full: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalPalette.current
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = full)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = palette.surface,
        contentColor = palette.ink,
        scrimColor = palette.ink.copy(alpha = 0.32f),
        shape = RoundedCornerShape(topStart = Space.sheetCorner, topEnd = Space.sheetCorner),
        dragHandle = {
            Box(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .width(32.dp)
                        .height(4.dp)
                        .background(palette.outline, RoundedCornerShape(2.dp))
                )
            }
        },
        contentWindowInsets = { WindowInsets.statusBars },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Space.page),
            verticalArrangement = Arrangement.Top,
        ) {
            if (title != null) {
                Text(
                    title,
                    style = uiTitle(),
                    color = palette.ink,
                    modifier = Modifier
                        .padding(top = 8.dp, bottom = 12.dp)
                        .semantics { paneTitle = title },
                )
            }
            content()
        }
    }
}
