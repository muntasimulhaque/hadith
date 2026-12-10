package io.github.muntasimulhaque.hadith.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.muntasimulhaque.hadith.ui.kit.ActionRow
import io.github.muntasimulhaque.hadith.ui.kit.AppSheet
import io.github.muntasimulhaque.hadith.ui.kit.ChoiceRow
import io.github.muntasimulhaque.hadith.ui.kit.SectionHead
import io.github.muntasimulhaque.hadith.ui.kit.SwitchRow
import io.github.muntasimulhaque.hadith.ui.theme.Inter
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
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
    val dailyEnabled: Boolean = false,
    val dailyMinute: Int = 7 * 60,
    val dailyBlocked: Boolean = false,
    val version: String = "",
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
    val previewArabic: String,
    val previewEnglish: String,
    val translations: String,
    val translationShow: String,
    val translationEnglish: String,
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
    val aboutBody: String,
    val aboutSource: String,
    val aboutFonts: String,
    val aboutLicense: String,
    val privacyBody: String,
    val close: String,
)

/**
 * Settings: theme, size, the translation, the daily hadith, and
 * the record of where the text came from. Every row says what it does and
 * nothing asks a question before the reading (owner decision, 0.1). The
 * daily row names the blocked state and offers the system door (0.4).
 */
@Composable
fun SettingsSheet(
    ui: SettingsUi,
    strings: SettingsStrings,
    onTheme: (String) -> Unit,
    onStep: (Int) -> Unit,
    onEnglish: (Boolean) -> Unit,
    onDaily: (Boolean) -> Unit,
    onTime: () -> Unit,
    onNotifications: () -> Unit,
    onAbout: () -> Unit,
    onPrivacy: () -> Unit,
    onFeedback: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalPalette.current
    AppSheet(
        title = strings.title,
        onDismiss = onDismiss,
        closeDescription = strings.close,
        full = true,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            SectionHead(strings.appearance)
            Column(Modifier.selectableGroup()) {
                ChoiceRow(strings.system, ui.theme == "system") { onTheme("system") }
                ChoiceRow(strings.light, ui.theme == "light") { onTheme("light") }
                ChoiceRow(strings.dark, ui.theme == "dark") { onTheme("dark") }
            }

            SectionHead(strings.text)
            ScaleRow(ui.step, onStep, strings.textSizeStep)
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .background(palette.background, RoundedCornerShape(Space.buttonCorner))
                    .padding(14.dp),
            ) {
                Text(
                    strings.previewArabic,
                    style = readingArabic(ui.step).copy(textDirection = TextDirection.Rtl),
                    color = palette.readingInk,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    strings.previewEnglish,
                    style = readingEnglish(ui.step),
                    color = palette.readingInk,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                )
            }

            SectionHead(strings.translations)
            SwitchRow(
                label = strings.translationShow,
                checked = ui.english,
                subtitle = strings.translationEnglish,
                onCheckedChange = onEnglish,
            )

            SectionHead(strings.daily)
            SwitchRow(
                label = strings.daily,
                checked = ui.dailyEnabled,
                onCheckedChange = onDaily,
                subtitle = when {
                    ui.dailyEnabled && ui.dailyBlocked -> strings.dailyBlocked
                    ui.dailyEnabled -> String.format(strings.dailyOn, formatHour(ui.dailyMinute, strings))
                    else -> strings.dailyOff
                },
            )
            if (ui.dailyBlocked) {
                ActionRow(label = strings.notificationSettings, onClick = onNotifications)
            }
            ActionRow(
                label = strings.dailyTime,
                subtitle = if (ui.dailyEnabled) formatHour(ui.dailyMinute, strings) else strings.dailyOff,
                onClick = onTime,
            )

            SectionHead(strings.about)
            ActionRow(strings.about, subtitle = String.format(strings.versionLabel, ui.version), onClick = onAbout)
            ActionRow(strings.privacy, onClick = onPrivacy)
            ActionRow(strings.feedback, onClick = onFeedback)
            Spacer(Modifier.heightIn(min = 32.dp))
        }
    }
}

private fun formatHour(minute: Int, strings: SettingsStrings): String {
    val hour = minute / 60
    val text = if (hour < 12) "AM" else "PM"
    return ((hour + 11) % 12 + 1).toString() + ":" + (minute % 60).toString().padStart(2, '0') + " " + text
}

/** The five steps, drawn as five marks with the chosen one filled. */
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
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .selectable(selected = chosen, role = Role.RadioButton) { onStep(index) }
                    .semantics { contentDescription = labelFormat.replace("%1\$d", index.toString()) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    "A",
                    fontFamily = Inter,
                    fontSize = (10 + index * 2).sp,
                    color = if (chosen) palette.ink else palette.muted,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.heightIn(min = 6.dp))
                Box(
                    Modifier
                        .size(if (chosen) 8.dp else 6.dp)
                        .background(if (chosen) palette.ink else palette.controlOutline, RoundedCornerShape(50)),
                )
            }
        }
    }
}

/** The About page: the app's name, its sources, its fonts, and its license. */
@Composable
fun AboutSheet(ui: SettingsUi, strings: SettingsStrings, onDismiss: () -> Unit) {
    val palette = LocalPalette.current
    AppSheet(
        title = strings.about,
        onDismiss = onDismiss,
        closeDescription = strings.close,
        scroll = true,
    ) {
        Text(strings.aboutBody, style = uiLabel(), color = palette.ink)
        Text(strings.aboutSource, style = uiMuted(), color = palette.muted, modifier = Modifier.padding(top = 12.dp))
        Text(strings.aboutFonts, style = uiMuted(), color = palette.muted, modifier = Modifier.padding(top = 12.dp))
        Text(String.format(strings.aboutLicense, ui.version), style = uiMuted(), color = palette.muted, modifier = Modifier.padding(top = 12.dp))
        Spacer(Modifier.heightIn(min = 24.dp))
    }
}

/** The privacy page: what the app keeps, and what it never touches. */
@Composable
fun PrivacySheet(strings: SettingsStrings, onDismiss: () -> Unit) {
    val palette = LocalPalette.current
    AppSheet(
        title = strings.privacy,
        onDismiss = onDismiss,
        closeDescription = strings.close,
        scroll = true,
    ) {
        Text(strings.privacyBody, style = uiLabel(), color = palette.ink)
        Spacer(Modifier.heightIn(min = 24.dp))
    }
}
