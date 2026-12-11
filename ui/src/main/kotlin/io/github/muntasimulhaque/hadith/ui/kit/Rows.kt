package io.github.muntasimulhaque.hadith.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.muntasimulhaque.hadith.ui.glyph.Glyph
import io.github.muntasimulhaque.hadith.ui.glyph.GlyphIcon
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.Space
import io.github.muntasimulhaque.hadith.ui.theme.uiLabel
import io.github.muntasimulhaque.hadith.ui.theme.uiLabelMedium
import io.github.muntasimulhaque.hadith.ui.theme.uiMuted

/** A small heading above a group. */
@Composable
fun SectionHead(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = uiMuted(),
        color = LocalPalette.current.muted,
        modifier = modifier.padding(top = 20.dp, bottom = 6.dp).semantics { heading() },
    )
}

/** A row that chooses one of a few: a ring, a dot when chosen, and a word. */
@Composable
fun ChoiceRow(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: String? = null,
    onClick: () -> Unit,
) {
    val palette = LocalPalette.current
    Row(
        modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(Space.buttonCorner))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(20.dp).clip(CircleShape).background(palette.ink.copy(alpha = 0.001f)))
            Box(
                Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(if (selected) palette.teal else Color.Transparent)
            )
            if (selected) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(palette.background))
            } else {
                Box(Modifier.size(18.dp).clip(CircleShape).background(palette.controlOutline))
                Box(Modifier.size(16.dp).clip(CircleShape).background(palette.surface))
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = uiLabelMedium(), color = palette.ink)
            if (subtitle != null) Text(subtitle, style = uiMuted(), color = palette.muted)
        }
        if (trailing != null) {
            Text(trailing, style = uiMuted(), color = palette.muted)
        }
    }
}

/**
 * A switch and its word. The whole row toggles, so the word is as much the
 * switch as the thumb is. The track is the accent when it is on, and the row
 * carries the corner every row that answers a touch wears, so the feedback is
 * the row's shape and not its rectangle (owner decision, 1.0).
 */
@Composable
fun SwitchRow(
    label: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onCheckedChange: (Boolean) -> Unit,
) {
    val palette = LocalPalette.current
    Row(
        modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clip(RoundedCornerShape(Space.buttonCorner))
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = uiLabelMedium(), color = palette.ink)
            if (subtitle != null) Text(subtitle, style = uiMuted(), color = palette.muted)
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.background,
                checkedTrackColor = palette.teal,
                uncheckedThumbColor = palette.muted,
                uncheckedTrackColor = palette.controlOutline,
                uncheckedBorderColor = palette.controlOutline,
            ),
        )
    }
}

/**
 * A row that acts, in the text button's shape, full width. The clip is what
 * keeps the touch feedback inside the row's corner; without it the ripple is
 * the layout's rectangle and the shape is only paint (owner decision, 0.8;
 * 1.0 gave this row the clip the others already had).
 */
@Composable
fun ActionRow(
    label: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: () -> Unit,
) {
    val palette = LocalPalette.current
    Row(
        modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(Space.buttonCorner))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = uiLabelMedium(), color = palette.ink)
            if (subtitle != null) Text(subtitle, style = uiMuted(), color = palette.muted)
        }
        GlyphIcon(Glyph.ChevronRight, palette.muted, size = 18)
    }
}

/** A page's note when it has nothing to show. */
@Composable
fun EmptyNote(title: String, body: String, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            title,
            style = uiLabelMedium(),
            color = palette.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            body,
            style = uiLabel(),
            color = palette.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
