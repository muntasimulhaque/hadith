package io.github.muntasimulhaque.hadith.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.Space
import io.github.muntasimulhaque.hadith.ui.theme.uiLabelMedium

/**
 * The one shape for a word that acts: ink, on a rounded ground, never the
 * rubric. A heading or a name is bare type; anything that answers a touch is
 * this (owner decision, 0.1).
 *
 * A chosen word (a tab) wears the ink solid with paper text, the same chosen
 * shape the text-size row uses; an unchosen tab wears the light wash. The
 * selected state is carried to TalkBack as a tab, not as a button (owner
 * decision, 0.7).
 */
@Composable
fun TextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean? = null,
) {
    val palette = LocalPalette.current
    val chosen = selected == true
    val interaction = if (selected != null) {
        Modifier.selectable(
            selected = selected,
            enabled = enabled,
            role = Role.Tab,
            onClick = onClick,
        )
    } else {
        Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick)
    }
    Box(
        modifier
            .defaultMinSize(minHeight = Space.buttonHeight)
            .background(
                if (chosen) palette.ink else palette.ink.copy(alpha = if (enabled) 0.06f else 0.03f),
                RoundedCornerShape(Space.buttonCorner),
            )
            .then(interaction)
            .padding(horizontal = Space.buttonPadding, vertical = Space.buttonHeight / 5),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = uiLabelMedium(),
            color = when {
                chosen -> palette.background
                enabled -> palette.ink
                else -> palette.muted
            },
        )
    }
}
