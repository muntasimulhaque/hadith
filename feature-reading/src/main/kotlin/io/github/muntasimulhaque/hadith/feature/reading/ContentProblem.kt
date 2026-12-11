package io.github.muntasimulhaque.hadith.feature.reading

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.muntasimulhaque.hadith.ui.kit.TextButton
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.uiLabel
import io.github.muntasimulhaque.hadith.ui.theme.uiTitle

/** The page that says the text could not be opened, and offers to try again. */
@Composable
fun ContentProblem(storage: Boolean, onRetry: () -> Unit) {
    val palette = LocalPalette.current
    Box(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            androidx.compose.material3.Text(
                stringResource(if (storage) R.string.reading_problem_storage_title else R.string.reading_problem_title),
                style = uiTitle(),
                color = palette.ink,
            )
            androidx.compose.material3.Text(
                stringResource(if (storage) R.string.reading_problem_storage_body else R.string.reading_problem_body),
                style = uiLabel(),
                color = palette.muted,
            )
            TextButton(stringResource(R.string.reading_retry), onRetry)
        }
    }
}
