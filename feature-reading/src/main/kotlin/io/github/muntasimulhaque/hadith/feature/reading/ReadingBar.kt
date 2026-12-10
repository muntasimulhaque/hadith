package io.github.muntasimulhaque.hadith.feature.reading

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.muntasimulhaque.hadith.ui.glyph.Glyph
import io.github.muntasimulhaque.hadith.ui.glyph.GlyphIcon
import io.github.muntasimulhaque.hadith.ui.kit.GlyphButton
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.Space
import io.github.muntasimulhaque.hadith.ui.theme.uiMuted
import io.github.muntasimulhaque.hadith.ui.theme.uiNumber
import io.github.muntasimulhaque.hadith.ui.theme.uiTitle

/**
 * The bar: the book and the chapter on the leading edge, the three doors on the
 * trailing edge. It wears the page, no elevation and no hairline, and the
 * chapter's line is the only quiet words on it (owner decision, 0.1). The cue
 * says how far into the book the reader stands (owner decision, 0.3). The book
 * glyph makes the leading door visible, and the chapter column takes what the
 * cue leaves instead of squeezing the cue to nothing (owner decision, 0.4).
 */
@Composable
fun ReadingBar(
    title: String,
    subtitle: String,
    cue: String?,
    cueDescription: String?,
    onBrowse: () -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
    measure: Dp = Space.measure,
    searchDescription: String,
    settingsDescription: String,
    browseDescription: String,
) {
    val palette = LocalPalette.current
    Box(modifier.background(palette.background).heightIn(min = Space.bar)) {
        Row(
            Modifier
                .widthIn(max = measure)
                .fillMaxWidth()
                .align(Alignment.Center)
                .heightIn(min = Space.bar)
                .padding(start = Space.page / 2, end = Space.page / 4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(Space.buttonCorner))
                    .clickable(role = Role.Button, onClickLabel = browseDescription, onClick = onBrowse)
                    .padding(horizontal = Space.page / 2, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlyphIcon(Glyph.Books, palette.muted, size = 20)
                Column(Modifier.weight(1f).padding(start = 8.dp)) {
                    Text(title, style = uiTitle(), color = palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(subtitle, style = uiMuted(), color = palette.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (cue != null) {
                    Text(
                        cue,
                        style = uiNumber(),
                        color = palette.muted,
                        maxLines = 1,
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .then(
                                if (cueDescription != null) {
                                    Modifier.semantics { contentDescription = cueDescription }
                                } else {
                                    Modifier
                                }
                            ),
                    )
                }
            }
            GlyphButton(Glyph.Search, searchDescription, onSearch)
            GlyphButton(Glyph.Settings, settingsDescription, onSettings)
        }
    }
}
