package io.github.muntasimulhaque.hadith.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.muntasimulhaque.hadith.ui.kit.ActionRow
import io.github.muntasimulhaque.hadith.ui.kit.AppSheet
import io.github.muntasimulhaque.hadith.ui.kit.SectionHead
import io.github.muntasimulhaque.hadith.ui.kit.SwitchRow
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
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
    val translations: String,
    val translationShow: String,
    val translationEnglish: String,
    val reading: String,
    val readingSubtitle: String,
    val moreSettings: String,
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
    val aboutGrade: String,
    val aboutFonts: String,
    val aboutLicense: String,
    val privacyBody: String,
    val close: String,
)

/**
 * Settings: the reading settings' door, the daily hadith, and the record of
 * where the text came from.
 *
 * The theme, the five text sizes, and the translation live in the reading
 * settings, over the page, where the reader can see them change (owner
 * decision, 0.5). Every row says what it does and nothing asks a question
 * before the reading (owner decision, 0.1). The daily row names the blocked
 * state and offers the system door (0.4).
 */
@Composable
fun SettingsSheet(
    ui: SettingsUi,
    strings: SettingsStrings,
    onDaily: (Boolean) -> Unit,
    onTime: () -> Unit,
    onNotifications: () -> Unit,
    onAbout: () -> Unit,
    onPrivacy: () -> Unit,
    onFeedback: () -> Unit,
    onReading: () -> Unit,
    onDismiss: () -> Unit,
) {
    AppSheet(
        title = strings.title,
        onDismiss = onDismiss,
        closeDescription = strings.close,
        backDescription = strings.back,
        onBack = onDismiss,
        full = true,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            ActionRow(
                label = strings.reading,
                subtitle = strings.readingSubtitle,
                onClick = onReading,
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

/** The About page: the app's name, its sources, its fonts, and its license. */
@Composable
fun AboutSheet(ui: SettingsUi, strings: SettingsStrings, onDismiss: () -> Unit) {
    val palette = LocalPalette.current
    AppSheet(
        title = strings.about,
        onDismiss = onDismiss,
        closeDescription = strings.close,
        backDescription = strings.back,
        onBack = onDismiss,
        scroll = true,
    ) {
        Text(strings.aboutBody, style = uiLabel(), color = palette.ink)
        Text(strings.aboutSource, style = uiMuted(), color = palette.muted, modifier = Modifier.padding(top = 12.dp))
        Text(strings.aboutGrade, style = uiMuted(), color = palette.muted, modifier = Modifier.padding(top = 12.dp))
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
        backDescription = strings.back,
        onBack = onDismiss,
        scroll = true,
    ) {
        Text(strings.privacyBody, style = uiLabel(), color = palette.ink)
        Spacer(Modifier.heightIn(min = 24.dp))
    }
}
