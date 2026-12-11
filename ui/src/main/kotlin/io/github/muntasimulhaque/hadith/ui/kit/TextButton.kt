package io.github.muntasimulhaque.hadith.ui.kit

import androidx.compose.foundation.background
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
 * A chosen word (a tab) wears the ink solid with paper text, the same chosen
 * shape the text-size row uses; an unchosen tab wears the light wash. The
 * selected state is carried to TalkBack as a tab, not as a button (owner
 * decision, 0.7). The one primary act of a sheet, the share image, wears the
 * same ink solid as a filled button, not as a chosen tab
 * (owner decision, 0.9). A disabled word wears the pale wash and the muted
 * ink, whether it would have been filled or not.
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
    val solid = chosen || filled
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
                    solid -> palette.ink
                    else -> palette.ink.copy(alpha = 0.06f)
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
                solid -> palette.background
                else -> palette.ink
            },
        )
    }
}
