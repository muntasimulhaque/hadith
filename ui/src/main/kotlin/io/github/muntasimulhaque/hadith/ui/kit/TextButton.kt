package io.github.muntasimulhaque.hadith.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.Space
import io.github.muntasimulhaque.hadith.ui.theme.uiLabelMedium

/**
 * The one shape for a word that acts: ink, on a pill, never the rubric. A
 * heading or a name is bare type; anything that answers a touch is this
 * (owner decision, 0.1; 0.8 gave it the pill and the 40 dp face).
 *
 * The pill is 40 dp, the Material button height, inside a 48 dp target. The
 * visual is shorter than the target on purpose: a reader's thumb gets the
 * floor, and the page gets the lighter line. The clip is what keeps the touch
 * feedback inside the pill; without it the ripple is the layout's rectangle
 * and the shape is only paint (owner decision, 0.8).
 *
 * A chosen word (a tab) wears the accent's own wash with its words in the
 * accent and a ring to match, so the choice reads at a glance without a solid
 * field: the pills in Contents and in Search are the same shape and the same
 * rule. An unchosen tab wears the light ink wash. The selected state is
 * carried to TalkBack as a tab, not as a button (owner decision, 0.7). The one
 * primary act of a sheet, the share image, is the only solid field in the
 * app, and it is filled in the accent with the page's ground for its words;
 * ink is type, never a field (owner decision, 1.0; 0.9 gave it ink). A
 * disabled word wears the pale wash and the muted ink, whether it would have
 * been filled or not.
 */
@Composable
fun TextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean? = null,
    filled: Boolean = false,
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
            .minimumInteractiveComponentSize()
            .height(Space.button)
            .clip(CircleShape)
            .background(
                when {
                    !enabled -> palette.ink.copy(alpha = 0.03f)
                    filled -> palette.teal
                    chosen -> palette.tealSelected
                    else -> palette.ink.copy(alpha = 0.06f)
                },
            )
            .then(
                if (chosen && enabled) {
                    Modifier.border(1.dp, palette.teal, CircleShape)
                } else {
                    Modifier
                },
            )
            .then(interaction)
            .padding(horizontal = Space.buttonPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = uiLabelMedium(),
            color = when {
                !enabled -> palette.muted
                filled -> palette.background
                chosen -> palette.teal
                else -> palette.ink
            },
        )
    }
}
