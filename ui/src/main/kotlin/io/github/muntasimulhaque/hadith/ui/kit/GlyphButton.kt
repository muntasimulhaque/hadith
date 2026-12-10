package io.github.muntasimulhaque.hadith.ui.kit

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import io.github.muntasimulhaque.hadith.ui.glyph.Glyph
import io.github.muntasimulhaque.hadith.ui.glyph.GlyphIcon
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.Space

/** A target around one glyph, with the words it stands for. */
@Composable
fun GlyphButton(
    glyph: Glyph,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    enabled: Boolean = true,
    tint: androidx.compose.ui.graphics.Color? = null,
    state: String? = null,
    target: Dp = Space.icon,
    glyphSize: Int = 24,
) {
    val palette = LocalPalette.current
    Box(
        modifier
            .size(target)
            .background(androidx.compose.ui.graphics.Color.Transparent, CircleShape)
            .clickable(
                role = Role.Button,
                interactionSource = null,
                indication = ripple(bounded = false, radius = target / 2),
                enabled = enabled,
                onClick = onClick,
            )
            .semantics {
                contentDescription = description
                if (state != null) stateDescription = state
            },
        contentAlignment = Alignment.Center,
    ) {
        GlyphIcon(glyph, tint ?: if (enabled) palette.ink else palette.muted, filled = filled, size = glyphSize)
    }
}
