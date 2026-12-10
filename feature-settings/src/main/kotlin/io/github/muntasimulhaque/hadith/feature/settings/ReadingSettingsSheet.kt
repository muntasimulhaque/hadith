package io.github.muntasimulhaque.hadith.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.muntasimulhaque.hadith.ui.kit.ActionRow
import io.github.muntasimulhaque.hadith.ui.kit.AppSheet
import io.github.muntasimulhaque.hadith.ui.kit.SectionHead
import io.github.muntasimulhaque.hadith.ui.kit.SwitchRow
import io.github.muntasimulhaque.hadith.ui.theme.Literata
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.NightBackground
import io.github.muntasimulhaque.hadith.ui.theme.PaperBackground
import io.github.muntasimulhaque.hadith.ui.theme.Space
import io.github.muntasimulhaque.hadith.ui.theme.Steps
import io.github.muntasimulhaque.hadith.ui.theme.chapterArabic
import io.github.muntasimulhaque.hadith.ui.theme.chapterEnglish
import io.github.muntasimulhaque.hadith.ui.theme.uiMuted

/**
 * The reading settings: theme, the five text sizes, and the English
 * translation, over the page.
 *
 * The sheet is a half sheet with a light scrim, and the page above it changes
 * as the reader chooses. Typography is felt here, not configured in another
 * room (owner decision, 0.5). The text size comes first because it is the
 * control a reader reaches for; a half sheet that opened on the theme would
 * put the size row below the fold (owner decision, 0.6). The app's own
 * settings, the daily hadith and the record of the text, live behind More
 * settings.
 */
@Composable
fun ReadingSettingsSheet(
    ui: SettingsUi,
    strings: SettingsStrings,
    onTheme: (String) -> Unit,
    onStep: (Int) -> Unit,
    onEnglish: (Boolean) -> Unit,
    onMore: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalPalette.current
    AppSheet(
        title = strings.reading,
        onDismiss = onDismiss,
        closeDescription = strings.close,
        scroll = true,
        scrim = palette.scrim.copy(alpha = 0.10f),
    ) {
        SectionHead(strings.text)
        Column(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
            Text(
                stringResource(R.string.settings_preview_arabic),
                style = chapterArabic(ui.step).copy(textDirection = TextDirection.Rtl),
                color = palette.teal,
            )
            Text(
                stringResource(R.string.settings_preview_english),
                style = chapterEnglish(ui.step),
                color = palette.muted,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        ScaleRow(ui.step, onStep, strings.textSizeStep)

        SectionHead(strings.appearance)
        Row(
            Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ThemeSwatch(strings.system, ui.theme == "system", selectedSystem = true) { onTheme("system") }
            ThemeSwatch(strings.light, ui.theme == "light", light = true) { onTheme("light") }
            ThemeSwatch(strings.dark, ui.theme == "dark", dark = true) { onTheme("dark") }
        }

        SectionHead(strings.translations)
        SwitchRow(
            label = strings.translationShow,
            checked = ui.english,
            subtitle = strings.translationEnglish,
            onCheckedChange = onEnglish,
        )

        Spacer(Modifier.height(8.dp))
        ActionRow(label = strings.moreSettings, onClick = onMore)
        Spacer(Modifier.height(24.dp))
    }
}

/**
 * One of the three grounds, drawn as the page it is. The chosen one wears an
 * ink ring; the labels are the reader's words, not the storage values.
 */
@Composable
private fun RowScope.ThemeSwatch(
    label: String,
    selected: Boolean,
    light: Boolean = false,
    dark: Boolean = false,
    selectedSystem: Boolean = false,
    onClick: () -> Unit,
) {
    val palette = LocalPalette.current
    val ring = if (selected) palette.ink else palette.controlOutline
    Column(
        Modifier
            .weight(1f)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = label },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(if (selected) 2.dp else 1.dp, ring, RoundedCornerShape(12.dp)),
        ) {
            when {
                selectedSystem -> Row(Modifier.fillMaxWidth().fillMaxHeight()) {
                    Box(Modifier.weight(1f).fillMaxHeight().background(PaperBackground))
                    Box(Modifier.weight(1f).fillMaxHeight().background(NightBackground))
                }
                light -> Box(Modifier.fillMaxWidth().fillMaxHeight().background(PaperBackground))
                dark -> Box(Modifier.fillMaxWidth().fillMaxHeight().background(NightBackground))
                else -> Unit
            }
            if (selected) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(6.dp)
                        .background(palette.ink, RoundedCornerShape(50)),
                )
            }
        }
        Text(
            label,
            style = uiMuted(),
            color = if (selected) palette.ink else palette.muted,
            maxLines = 1,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

/**
 * The five steps, drawn as five sizes of one letter. The chosen segment is a
 * filled shape, not a dot; the reader sees the weight as well as reads it.
 */
@Composable
fun ScaleRow(step: Int, onStep: (Int) -> Unit, labelFormat: String) {
    val palette = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (index in 1..5) {
            val chosen = Steps.index(step) == index - 1
            val description = labelFormat.replace("%1\$d", index.toString())
            Box(
                Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (chosen) palette.ink else palette.background)
                    .border(
                        1.dp,
                        if (chosen) palette.ink else palette.controlOutline,
                        RoundedCornerShape(14.dp),
                    )
                    .selectable(selected = chosen, role = Role.RadioButton) { onStep(index) }
                    .semantics { contentDescription = description },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(R.string.settings_text_size_mark),
                    style = androidx.compose.ui.text.TextStyle(
                        fontFamily = Literata,
                        fontSize = (12 + index * 2).sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                    ),
                    color = if (chosen) palette.background else palette.ink,
                )
            }
        }
    }
}
