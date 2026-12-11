package io.github.muntasimulhaque.hadith.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.muntasimulhaque.hadith.ui.glyph.Glyph
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.Space
import io.github.muntasimulhaque.hadith.ui.theme.uiMuted

/**
 * The app's one sheet: the page's surface, a 28 dp corner, a tappable handle,
 * an optional back door, and the sheet's spoken name. There is no close cross:
 * the handle, the scrim, and Back are the three ways out, and a nested sheet
 * walks back one level instead of closing the whole stack (owner decision, 0.6;
 * 0.1 drew a close cross).
 *
 * The handle is a real 48 dp target, not a decorative pill, so a reader who
 * cannot swipe still has a single pointer out. Its target is the mark under
 * the thumb and not the whole strip, so the touch feedback is the mark's own
 * shape instead of a band of the glass (owner decision, 1.1; 1.0 gave the
 * target the strip's width). The sheet's name
 * is a pane
 * title for TalkBack and is never drawn; the one visible word in the header is
 * a small level label, a book's name above its chapters, and every other sheet
 * opens on its own content (owner decision, 0.9; 0.8; 0.1; 0.4; 0.6). The
 * sheet rises above the keyboard and tells its content
 * when it has arrived, so a field can take the focus then (owner decision, 0.3). A sheet whose body can grow scrolls itself; a sheet that owns a list
 * leaves the list to scroll (owner decision, 0.4).
 *
 * The navigation band belongs to the sheet's edge, not to its content: the
 * inset is applied outside the scroll, so a body that scrolls cannot pass
 * under the gesture bar and lose its last line there. Material already
 * consumes the same inset in its own content, so this padding usually
 * measures zero; it is here so the edge is the sheet's own rule and not a
 * library's detail (owner decision, 1.0).
 *
 * The side gutter is 16 dp, closer to the edge than the reading's page, and
 * the content is capped to the reading's measure on a wide window. The list
 * gets the width; the text does not become a wall (owner decision, 0.8). A
 * sheet whose rows must span the glass, like Search's results, sets
 * [gutter] false and gives the gutter to its own rows, so a result is a
 * rectangle of the page and not a narrow card (owner decision, 1.1).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSheet(
    title: String?,
    onDismiss: () -> Unit,
    paneTitle: String? = null,
    closeDescription: String? = null,
    backDescription: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    full: Boolean = false,
    scrim: Color? = null,
    onExpanded: () -> Unit = {},
    scroll: Boolean = false,
    gutter: Boolean = true,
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
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = true),
        dragHandle = {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(Space.icon),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(Space.icon)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onDismiss)
                        .semantics {
                            if (closeDescription != null) contentDescription = closeDescription
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .width(40.dp)
                            .height(4.dp)
                            .background(palette.controlOutline, RoundedCornerShape(2.dp))
                    )
                }
            }
        },
        contentWindowInsets = { WindowInsets.safeDrawing.union(WindowInsets.ime) },
    ) {
        val body = if (scroll) Modifier.verticalScroll(scrollState) else Modifier
        val name = paneTitle ?: title
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier
                    .widthIn(max = Space.measure)
                    .fillMaxWidth()
                    // The sheet's last row must stay above the navigation bar, or
                    // the bar swallows the tap that would have chosen it. The inset
                    // is applied to the edge, before the scroll, so the body cannot
                    // slide under the bar (owner decision, 1.0).
                    .navigationBarsPadding()
                    .then(body)
                    .semantics {
                        if (name != null) this.paneTitle = name
                    }
                    .padding(horizontal = if (gutter) Space.sheet else 0.dp),
                verticalArrangement = Arrangement.Top,
            ) {
                if (title != null || onBack != null || trailing != null) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (onBack != null) {
                            GlyphButton(
                                Glyph.ChevronLeft,
                                backDescription ?: "",
                                onBack,
                            )
                        } else {
                            Box(Modifier.width(4.dp))
                        }
                        if (title != null) {
                            Text(
                                title,
                                style = uiMuted(),
                                color = palette.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = if (onBack == null) 0.dp else 4.dp)
                            )
                        } else {
                            Box(Modifier.weight(1f))
                        }
                        if (trailing != null) {
                            trailing()
                        }
                    }
                }
                content()
            }
        }
    }
}
