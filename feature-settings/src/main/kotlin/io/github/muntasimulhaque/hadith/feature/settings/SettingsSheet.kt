package io.github.muntasimulhaque.hadith.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import io.github.muntasimulhaque.hadith.data.ContentDatabase
import io.github.muntasimulhaque.hadith.ui.kit.ActionRow
import io.github.muntasimulhaque.hadith.ui.kit.AppSheet
import io.github.muntasimulhaque.hadith.ui.kit.ChoiceRow
import io.github.muntasimulhaque.hadith.ui.kit.Hairline
import io.github.muntasimulhaque.hadith.ui.kit.SectionHead
import io.github.muntasimulhaque.hadith.ui.kit.SwitchRow
import io.github.muntasimulhaque.hadith.ui.kit.TextButton
import io.github.muntasimulhaque.hadith.ui.theme.Kitab
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.Space
import io.github.muntasimulhaque.hadith.ui.theme.Steps
import io.github.muntasimulhaque.hadith.ui.theme.readingArabic
import io.github.muntasimulhaque.hadith.ui.theme.readingEnglish
import io.github.muntasimulhaque.hadith.ui.theme.uiLabel
import io.github.muntasimulhaque.hadith.ui.theme.uiMuted

/** What Settings draws, handed from the app. */
data class SettingsUi(
    val language: String = "system",
    val theme: String = "system",
    val step: Int = 3,
    val english: Boolean = true,
    val bangla: String? = null,
    val translations: List<ContentDatabase.Translation> = emptyList(),
    val dailyEnabled: Boolean = false,
    val dailyMinute: Int = 7 * 60,
    val dailyBlocked: Boolean = false,
    val version: String = "",
)

/** Every sentence Settings, About, and Privacy say, in one place. */
data class SettingsStrings(
    val title: String,
    val language: String,
    val system: String,
    val english: String,
    val bangla: String,
    val appearance: String,
    val light: String,
    val dark: String,
    val text: String,
    val previewArabic: String,
    val previewEnglish: String,
    val translations: String,
    val translationEnglish: String,
    val translationBangla: String,
    val translationNone: String,
    val translationBy: String,
    val daily: String,
    val dailyOn: String,
    val dailyOff: String,
    val dailyBlocked: String,
    val dailyTime: String,
    val hourTitle: String,
    val hourLabel: String,
    val hourAround: String,
    val cancel: String,
    val set: String,
    val about: String,
    val versionLabel: String,
    val credits: String,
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
 * Settings: language, theme, size, the translations, the daily hadith, and
 * the record of where the text came from. Every row says what it does and
 * nothing asks a question before the reading (owner decision, 0.1).
 */
@Composable
fun SettingsSheet(
    ui: SettingsUi,
    strings: SettingsStrings,
    onLanguage: (String) -> Unit,
    onTheme: (String) -> Unit,
    onStep: (Int) -> Unit,
    onEnglish: (Boolean) -> Unit,
    onBangla: (String?) -> Unit,
    onDaily: (Boolean) -> Unit,
    onMinute: (Int) -> Unit,
    onAbout: () -> Unit,
    onPrivacy: () -> Unit,
    onFeedback: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalPalette.current
    AppSheet(title = strings.title, onDismiss = onDismiss, full = true) {
        Column(Modifier.fillMaxWidth().heightIn(min = 320.dp).verticalScroll(rememberScrollState())) {
            SectionHead(strings.language)
            ChoiceRow(strings.system, ui.language == "system") { onLanguage("system") }
            ChoiceRow(strings.english, ui.language == "en") { onLanguage("en") }
            ChoiceRow(strings.bangla, ui.language == "bn") { onLanguage("bn") }

            SectionHead(strings.appearance)
            ChoiceRow(strings.system, ui.theme == "system") { onTheme("system") }
            ChoiceRow(strings.light, ui.theme == "light") { onTheme("light") }
            ChoiceRow(strings.dark, ui.theme == "dark") { onTheme("dark") }

            SectionHead(strings.text)
            ScaleRow(ui.step, onStep)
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
                    style = readingEnglish(ui.step, bangla = ui.language == "bn"),
                    color = palette.readingInk,
                    modifier = Modifier.fillMaxWidth().padding(top = Spacer12),
                )
            }

            SectionHead(strings.translations)
            SwitchRow(
                label = strings.translationEnglish,
                checked = ui.english,
                onCheckedChange = onEnglish,
            )
            if (ui.translations.any { it.attached != null }) {
                for (translation in ui.translations.filter { it.attached != null }) {
                    ChoiceRow(
                        label = strings.translationBangla,
                        selected = ui.bangla == translation.id,
                        subtitle = String.format(strings.translationBy, translation.name),
                        onClick = { onBangla(translation.id) },
                    )
                }
                if (ui.bangla != null) {
                    ChoiceRow(strings.translationNone, selected = false) { onBangla(null) }
                }
            }

            SectionHead(strings.daily)
            SwitchRow(
                label = strings.daily,
                checked = ui.dailyEnabled,
                onCheckedChange = onDaily,
                subtitle = when {
                    ui.dailyBlocked -> strings.dailyBlocked
                    ui.dailyEnabled -> String.format(strings.dailyOn, formatHour(ui.dailyMinute, strings))
                    else -> strings.dailyOff
                },
            )
            ActionRow(
                label = strings.dailyTime,
                subtitle = if (ui.dailyEnabled) formatHour(ui.dailyMinute, strings) else strings.dailyOff,
                onClick = { /* the hour sheet is opened by the app on this callback */ },
            )

            SectionHead(strings.about)
            ActionRow(strings.about, subtitle = String.format(strings.versionLabel, ui.version), onClick = onAbout)
            ActionRow(strings.credits, onClick = onAbout)
            ActionRow(strings.privacy, onClick = onPrivacy)
            ActionRow(strings.feedback, onClick = onFeedback)
            Spacer(Modifier.height(32.dp))
        }
    }
}

private val Spacer12 = 12.dp

private fun formatHour(minute: Int, strings: SettingsStrings): String {
    val hour = minute / 60
    val text = if (hour < 12) "AM" else "PM"
    return ((hour + 11) % 12 + 1).toString() + ":" + (minute % 60).toString().padStart(2, '0') + " " + text
}

/** The five steps, drawn as five marks with the chosen one filled. */
@Composable
fun ScaleRow(step: Int, onStep: (Int) -> Unit) {
    val palette = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().height(48.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (index in 1..5) {
            val chosen = Steps.index(step) == index - 1
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { onStep(index) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    "A",
                    fontFamily = Kitab,
                    fontSize = (10 + index * 2).dp.value.let { androidx.compose.ui.unit.TextUnit(it, androidx.compose.ui.unit.TextUnitType.Sp) },
                    color = if (chosen) palette.ink else palette.muted,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                androidx.compose.foundation.layout.Box(
                    Modifier
                        .size(if (chosen) 8.dp else 6.dp)
                        .background(if (chosen) palette.ink else palette.outline, RoundedCornerShape(50)),
                )
            }
        }
    }
}

/** The About page: the app's name, its sources, its fonts, and its license. */
@Composable
fun AboutSheet(ui: SettingsUi, strings: SettingsStrings, onDismiss: () -> Unit) {
    val palette = LocalPalette.current
    AppSheet(title = strings.about, onDismiss = onDismiss) {
        Text(strings.aboutBody, style = uiLabel(), color = palette.ink)
        Text(strings.aboutSource, style = uiMuted(), color = palette.muted, modifier = Modifier.padding(top = 12.dp))
        Text(strings.aboutFonts, style = uiMuted(), color = palette.muted, modifier = Modifier.padding(top = 12.dp))
        Text(String.format(strings.aboutLicense, ui.version), style = uiMuted(), color = palette.muted, modifier = Modifier.padding(top = 12.dp))
        TextButton(strings.close, onDismiss, Modifier.padding(top = 20.dp, bottom = 24.dp))
    }
}

/** The privacy page: what the app keeps, and what it never touches. */
@Composable
fun PrivacySheet(strings: SettingsStrings, onDismiss: () -> Unit) {
    val palette = LocalPalette.current
    AppSheet(title = strings.privacy, onDismiss = onDismiss) {
        Text(strings.privacyBody, style = uiLabel(), color = palette.ink)
        TextButton(strings.close, onDismiss, Modifier.padding(top = 20.dp, bottom = 24.dp))
    }
}
