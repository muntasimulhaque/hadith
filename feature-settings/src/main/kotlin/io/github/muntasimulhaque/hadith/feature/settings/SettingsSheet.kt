package io.github.muntasimulhaque.hadith.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.muntasimulhaque.hadith.core.paragraphs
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
import io.github.muntasimulhaque.hadith.ui.theme.readingArabic
import io.github.muntasimulhaque.hadith.ui.theme.readingEnglish
import io.github.muntasimulhaque.hadith.ui.theme.uiLabel
import io.github.muntasimulhaque.hadith.ui.theme.uiMuted

/** What Settings draws, handed from the app. */
data class SettingsUi(
    val theme: String = "system",
    val step: Int = 3,
    val english: Boolean = true,
    val keepScreenOn: Boolean = true,
    val dailyEnabled: Boolean = false,
    val dailyMinute: Int = 7 * 60,
    val dailyBlocked: Boolean = false,
    val version: String = "",
    val previewArabic: String = "",
    val previewEnglish: String = "",
)

/** Every sentence Settings, About, and Privacy say, in one place. */
data class SettingsStrings(
    val title: String,
    val system: String,
    val appearance: String,
    val light: String,
    val dark: String,
    val text: String,
    val textSizeStep: String,
    val translations: String,
    val translationShow: String,
    val screen: String,
    val translationUnder: String,
    val keepScreenOn: String,
    val keepScreenOnSubtitle: String,
    val previewArabic: String,
    val previewEnglish: String,
    val daily: String,
    val dailyOn: String,
    val dailyOff: String,
    val dailyBlocked: String,
    val notificationSettings: String,
    val dailyTime: String,
    val about: String,
    val versionLabel: String,
    val privacy: String,
    val feedback: String,
    val back: String,
    val aboutBody: String,
    val aboutSource: String,
    val aboutExplanation: String,
    val aboutGrade: String,
    val aboutFonts: String,
    val aboutLicense: String,
    val privacyBody: String,
    val close: String,
)

/**
 * Settings: one page, and the reading controls come first.
 *
 * The gear opens the reading's own controls over a live preview of the page the
 * reader is on, then the daily hadith, then the record of the text. There is no
 * "Reading" row and no "More settings": a reader looking for the daily hadith
 * should not have to know it lives behind the text size. A control is inline; a
 * door to prose, a picker, the system, or another app carries a chevron (owner
 * decision, 0.7; 0.5 kept the reading settings in their own sheet).
 *
 * The daily hadith is a door and not two controls: its switch and its hour live
 * on its own page, one level in, because a hub row that carries a switch and a
 * time side by side asks the reader to read two things where they asked to find
 * one, and the page that owns the feature should be able to turn it on
 * (owner decision, 1.0; 0.9 set the switch and the time inline).
 *
 * The theme, the five text sizes, the translation, and the screen-on choice are
 * all here, and the preview uses the reader's own current hadith, so typography
 * is felt, not described (owner decision, 0.7).
 */
@Composable
fun SettingsSheet(
    ui: SettingsUi,
    strings: SettingsStrings,
    onTheme: (String) -> Unit,
    onStep: (Int) -> Unit,
    onEnglish: (Boolean) -> Unit,
    onKeepScreenOn: (Boolean) -> Unit,
    onDailyPage: () -> Unit,
    onAbout: () -> Unit,
    onPrivacy: () -> Unit,
    onFeedback: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalPalette.current
    AppSheet(
        title = null,
        paneTitle = strings.title,
        onDismiss = onDismiss,
        closeDescription = strings.close,
        full = true,
        scrim = palette.scrim.copy(alpha = 0.10f),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            SectionHead(strings.text)
            ReadingPreview(ui, strings)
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
            // The control says the translation, not English: the language
            // belongs to the content, and a second one can arrive without
            // renaming the switch (owner decision, 1.2).
            SwitchRow(
                label = strings.translationShow,
                checked = ui.english,
                subtitle = strings.translationUnder,
                onCheckedChange = onEnglish,
            )
            SectionHead(strings.screen)
            SwitchRow(
                label = strings.keepScreenOn,
                checked = ui.keepScreenOn,
                subtitle = strings.keepScreenOnSubtitle,
                onCheckedChange = onKeepScreenOn,
            )

            SectionHead(strings.daily)
            ActionRow(
                label = strings.daily,
                subtitle = dailySummary(ui, strings),
                onClick = onDailyPage,
            )

            SectionHead(strings.about)
            ActionRow(strings.about, subtitle = String.format(strings.versionLabel, ui.version), onClick = onAbout)
            ActionRow(strings.privacy, onClick = onPrivacy)
            ActionRow(strings.feedback, onClick = onFeedback)
            Spacer(Modifier.heightIn(min = 24.dp))
        }
    }
}

/**
 * The page the reader is on, at the chosen step: the Arabic and, when the
 * translation is on, the English. It is the real first paragraph of the current
 * hadith, not a placeholder; the chapter strings are only the fallback while
 * the reading has not landed (owner decision, 0.7).
 */
@Composable
private fun ReadingPreview(ui: SettingsUi, strings: SettingsStrings) {
    val palette = LocalPalette.current
    val arabic = paragraphs(ui.previewArabic).firstOrNull()?.takeIf { it.isNotBlank() }
        ?: strings.previewArabic
    val english = paragraphs(ui.previewEnglish).firstOrNull()?.takeIf { it.isNotBlank() }
        ?: strings.previewEnglish
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Space.cardCorner))
            .background(palette.background)
            .padding(14.dp)
            .padding(bottom = 6.dp),
    ) {
        Text(
            arabic,
            style = readingArabic(ui.step).copy(textDirection = TextDirection.Rtl),
            color = palette.readingInk,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
        if (ui.english) {
            Text(
                english,
                style = readingEnglish(ui.step),
                color = palette.readingInk,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
        }
    }
}

/**
 * One of the three grounds, drawn as the page it is. The chosen one wears the
 * accent's ring; the labels are the reader's words, not the storage values.
 * The swatch alone answers the touch, so the feedback is the swatch and not
 * the label under it (owner decision, 1.1).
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
    val ring = if (selected) palette.teal else palette.controlOutline
    Column(
        Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(RoundedCornerShape(Space.controlCorner))
                .border(if (selected) 2.dp else 1.dp, ring, RoundedCornerShape(Space.controlCorner))
                .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
                .semantics { contentDescription = label },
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
                        .background(palette.teal, RoundedCornerShape(50)),
                )
            }
        }
        Text(
            label,
            style = uiMuted(),
            color = if (selected) palette.ink else palette.muted,
            maxLines = 1,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

/**
 * The five steps, drawn as five sizes of one letter. The chosen segment wears
 * the accent's wash, its ring, and its words: the reader sees the weight as
 * well as reads it, and the row holds no solid field. The segment is 40 dp and
 * the touch feedback is that segment, not the 48 dp air around it; the text
 * button's own rule (owner decision, 1.1; 1.0; 0.9; 0.7).
 */
@Composable
fun ScaleRow(step: Int, onStep: (Int) -> Unit, labelFormat: String) {
    val palette = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (index in 1..5) {
            val chosen = Steps.index(step) == index - 1
            val description = labelFormat.replace("%1\$d", index.toString())
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .clip(RoundedCornerShape(Space.controlCorner))
                        .background(if (chosen) palette.tealSelected else palette.background)
                        .border(
                            1.dp,
                            if (chosen) palette.teal else palette.controlOutline,
                            RoundedCornerShape(Space.controlCorner),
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
                        color = if (chosen) palette.teal else palette.ink,
                    )
                }
            }
        }
    }
}

private fun formatHour(minute: Int): String {
    val hour = minute / 60
    val text = if (hour < 12) "AM" else "PM"
    return ((hour + 11) % 12 + 1).toString() + ":" + (minute % 60).toString().padStart(2, '0') + " " + text
}

/** The one line a reader needs about the nudge: when it comes, or that it is off. */
private fun dailySummary(ui: SettingsUi, strings: SettingsStrings): String = when {
    ui.dailyEnabled && ui.dailyBlocked -> strings.dailyBlocked
    ui.dailyEnabled -> String.format(strings.dailyOn, formatHour(ui.dailyMinute))
    else -> strings.dailyOff
}

/**
 * The daily hadith's own page: the switch that turns it on, the hour it comes,
 * and the one dependency outside the app that can stop it. A page that owns the
 * feature owns the switch that turns it on, so a reader who opened the page to
 * move the hour is not sent back a level to do it (owner decision, 1.0).
 *
 * The permission to notify is asked for from the switch that needs it, never
 * when the page is merely opened, because a reader who came to look is not the
 * reader who came to set (owner decision, 0.1; 2.3 in the Quran app).
 */
@Composable
fun DailySheet(
    ui: SettingsUi,
    strings: SettingsStrings,
    onDaily: (Boolean) -> Unit,
    onTime: () -> Unit,
    onNotifications: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalPalette.current
    AppSheet(
        title = null,
        paneTitle = strings.daily,
        onDismiss = onDismiss,
        closeDescription = strings.close,
        backDescription = strings.back,
        onBack = onDismiss,
        full = true,
    ) {
        SwitchRow(
            label = strings.daily,
            checked = ui.dailyEnabled,
            onCheckedChange = onDaily,
            subtitle = if (ui.dailyEnabled) {
                String.format(strings.dailyOn, formatHour(ui.dailyMinute))
            } else {
                strings.dailyOff
            },
        )
        ActionRow(
            label = strings.dailyTime,
            subtitle = formatHour(ui.dailyMinute),
            onClick = onTime,
        )
        if (ui.dailyBlocked) {
            Text(
                strings.dailyBlocked,
                style = uiMuted(),
                color = palette.muted,
                modifier = Modifier.padding(top = 10.dp),
            )
            ActionRow(label = strings.notificationSettings, onClick = onNotifications)
        }
        Spacer(Modifier.heightIn(min = 24.dp))
    }
}

/** The About page: the app's name, its sources, its fonts, and its license. */
@Composable
fun AboutSheet(ui: SettingsUi, strings: SettingsStrings, onDismiss: () -> Unit) {
    val palette = LocalPalette.current
    AppSheet(
        title = null,
        paneTitle = strings.about,
        onDismiss = onDismiss,
        closeDescription = strings.close,
        backDescription = strings.back,
        onBack = onDismiss,
        full = true,
        scroll = true,
    ) {
        Text(strings.aboutBody, style = uiLabel(), color = palette.ink)
        Text(strings.aboutSource, style = uiMuted(), color = palette.muted, modifier = Modifier.padding(top = 10.dp))
        Text(strings.aboutExplanation, style = uiMuted(), color = palette.muted, modifier = Modifier.padding(top = 10.dp))
        Text(strings.aboutGrade, style = uiMuted(), color = palette.muted, modifier = Modifier.padding(top = 10.dp))
        Text(strings.aboutFonts, style = uiMuted(), color = palette.muted, modifier = Modifier.padding(top = 10.dp))
        Text(String.format(strings.aboutLicense, ui.version), style = uiMuted(), color = palette.muted, modifier = Modifier.padding(top = 10.dp))
        Spacer(Modifier.heightIn(min = 16.dp))
    }
}

/** The privacy page: what the app keeps, and what it never touches. */
@Composable
fun PrivacySheet(strings: SettingsStrings, onDismiss: () -> Unit) {
    val palette = LocalPalette.current
    AppSheet(
        title = null,
        paneTitle = strings.privacy,
        onDismiss = onDismiss,
        closeDescription = strings.close,
        backDescription = strings.back,
        onBack = onDismiss,
        full = true,
        scroll = true,
    ) {
        Text(strings.privacyBody, style = uiLabel(), color = palette.ink)
        Spacer(Modifier.heightIn(min = 16.dp))
    }
}
