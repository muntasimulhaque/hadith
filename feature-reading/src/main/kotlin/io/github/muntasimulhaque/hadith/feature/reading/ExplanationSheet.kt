package io.github.muntasimulhaque.hadith.feature.reading

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.muntasimulhaque.hadith.core.Explanation
import io.github.muntasimulhaque.hadith.ui.kit.AppSheet
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.Space
import io.github.muntasimulhaque.hadith.ui.theme.uiLabel
import io.github.muntasimulhaque.hadith.ui.theme.uiMuted

/**
 * HadeethEnc's explanation of the page, in its own sheet.
 *
 * The explanation is a separate voice, so it is never set as another
 * narration on the page. The sheet keeps HadeethEnc's words unchanged, says
 * which version it read, and names the source's own references beside the
 * text. The page's reading is still Sunnah.com's (owner decision, 1.3).
 */
@Composable
fun ExplanationSheet(explanation: Explanation, onDismiss: () -> Unit) {
    val palette = LocalPalette.current
    AppSheet(
        title = null,
        paneTitle = stringResource(R.string.reading_explanation_sheet_name),
        onDismiss = onDismiss,
        closeDescription = stringResource(R.string.action_close),
        full = true,
        scroll = true,
    ) {
        Text(
            explanation.text,
            style = uiLabel(),
            color = palette.readingInk,
        )
        val benefits = explanation.benefits.lines()
            .map { it.trim().removePrefix("-").removePrefix("•").trim() }
            .filter { it.isNotEmpty() }
        if (benefits.isNotEmpty()) {
            Text(
                stringResource(R.string.reading_explanation_benefits),
                style = uiMuted(),
                color = palette.teal,
                modifier = Modifier.padding(top = Space.sheet),
            )
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (line in benefits) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                        Text("·", style = uiLabel(), color = palette.teal)
                        Text(
                            line,
                            style = uiLabel(),
                            color = palette.readingInk,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }
        }
        val grade = explanation.grade.trim().removeSurrounding("[", "]")
        val sources = explanation.sources.trim()
        if (grade.isNotEmpty() || sources.isNotEmpty()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(top = Space.sheet),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (grade.isNotEmpty()) {
                    Text(
                        stringResource(R.string.reading_explanation_grade) + " " + grade,
                        style = uiMuted(),
                        color = palette.muted,
                    )
                }
                if (sources.isNotEmpty()) {
                    Text(
                        stringResource(R.string.reading_explanation_sources) + " " + sources,
                        style = uiMuted(),
                        color = palette.muted,
                    )
                }
            }
        }
        Text(
            stringResource(R.string.reading_explanation_credit, explanation.version),
            style = uiMuted(),
            color = palette.muted,
            modifier = Modifier.padding(top = Space.sheet),
        )
    }
}
