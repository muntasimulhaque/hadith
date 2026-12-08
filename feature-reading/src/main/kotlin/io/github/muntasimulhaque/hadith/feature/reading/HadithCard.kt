package io.github.muntasimulhaque.hadith.feature.reading

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import io.github.muntasimulhaque.hadith.core.Hadith
import io.github.muntasimulhaque.hadith.ui.kit.AppSheet
import io.github.muntasimulhaque.hadith.ui.kit.Hairline
import io.github.muntasimulhaque.hadith.ui.kit.TextButton
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.Space
import io.github.muntasimulhaque.hadith.ui.theme.readingArabic
import io.github.muntasimulhaque.hadith.ui.theme.uiLabel
import io.github.muntasimulhaque.hadith.ui.theme.uiMuted
import io.github.muntasimulhaque.hadith.ui.theme.uiTitle

/**
 * The hadith's card: where it came from, its grade, and its three acts.
 *
 * The hadith is on the page behind the card, so the card does not repeat it;
 * it names the reference and offers Copy, Share, and Save, in ink, never in
 * the rubric (owner decision, 0.1).
 */
@Composable
fun HadithCard(
    hadith: Hadith,
    collectionTitle: String,
    saved: Boolean,
    onDismiss: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit,
    titleFormat: String,
    inBookFormat: String,
    copyLabel: String,
    shareLabel: String,
    saveLabel: String,
    removeLabel: String,
    gradeLabel: String,
    gradeSahih: String,
    step: Int = 3,
) {
    val palette = LocalPalette.current
    AppSheet(title = null, onDismiss = onDismiss) {
        Text(
            titleFormat.replace("%1\$s", hadith.reference.number),
            style = uiTitle(),
            color = palette.ink,
        )
        Text(
            collectionTitle + " " + hadith.reference.number,
            style = uiMuted(),
            color = palette.muted,
            modifier = Modifier.padding(top = 2.dp),
        )
        Text(
            inBookFormat
                .replace("%1\$d", hadith.bookNumber.toString())
                .replace("%2\$d", hadith.inBookNumber.toString()),
            style = uiMuted(),
            color = palette.muted,
        )
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(gradeLabel, style = uiMuted(), color = palette.muted)
            Spacer(Modifier.width(6.dp))
            Text(hadith.gradeEn ?: gradeSahih, style = uiMuted(), color = palette.ink)
        }
        Hairline(Modifier.padding(vertical = 16.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(copyLabel, onCopy)
            TextButton(shareLabel, onShare)
            TextButton(if (saved) removeLabel else saveLabel, onSave)
        }
        Spacer(Modifier.height(24.dp))
    }
}
