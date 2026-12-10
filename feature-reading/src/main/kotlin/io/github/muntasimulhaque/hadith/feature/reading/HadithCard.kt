package io.github.muntasimulhaque.hadith.feature.reading

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.unit.dp
import io.github.muntasimulhaque.hadith.core.Hadith
import io.github.muntasimulhaque.hadith.ui.kit.AppSheet
import io.github.muntasimulhaque.hadith.ui.kit.Hairline
import io.github.muntasimulhaque.hadith.ui.kit.TextButton
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.uiMuted

/**
 * The hadith's card: where it came from, its grade, and its three acts.
 *
 * The hadith is on the page behind the card, so the card does not repeat it;
 * it names the reference and offers Copy, Share, and Save, in ink, never in
 * the rubric (owner decision, 0.1). The reference is the sheet's title, the
 * book and narration share one line, and the acts wrap when the text scale
 * asks them to (owner decision, 0.4).
 */
@OptIn(ExperimentalLayoutApi::class)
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
    whereFormat: String,
    inBookFormat: String,
    copyLabel: String,
    shareLabel: String,
    saveLabel: String,
    removeLabel: String,
    gradeLabel: String,
    gradeSahih: String,
    closeLabel: String,
) {
    val palette = LocalPalette.current
    val inBook = inBookFormat
        .replace("%1\$d", hadith.bookNumber.toString())
        .replace("%2\$d", hadith.inBookNumber.toString())
    val where = whereFormat
        .replace("%1\$s", collectionTitle)
        .replace("%2\$s", hadith.reference.number)
        .replace("%3\$s", inBook)
    AppSheet(
        title = titleFormat.replace("%1\$s", hadith.reference.number),
        onDismiss = onDismiss,
        closeDescription = closeLabel,
        scroll = true,
    ) {
        Text(where, style = uiMuted(), color = palette.muted)
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(gradeLabel, style = uiMuted(), color = palette.muted)
            Spacer(Modifier.width(6.dp))
            Text(hadith.gradeEn ?: gradeSahih, style = uiMuted(), color = palette.ink)
        }
        Hairline(Modifier.padding(vertical = 16.dp))
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TextButton(copyLabel, onCopy)
            TextButton(shareLabel, onShare)
            TextButton(if (saved) removeLabel else saveLabel, onSave)
        }
        Spacer(Modifier.height(24.dp))
    }
}
