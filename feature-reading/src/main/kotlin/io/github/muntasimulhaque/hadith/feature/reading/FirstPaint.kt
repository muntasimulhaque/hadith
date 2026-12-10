package io.github.muntasimulhaque.hadith.feature.reading

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.muntasimulhaque.hadith.ui.theme.ArabicLocale
import io.github.muntasimulhaque.hadith.ui.theme.EnglishLocale
import io.github.muntasimulhaque.hadith.ui.theme.Kitab
import io.github.muntasimulhaque.hadith.ui.theme.Literata
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.uiLabel

/**
 * The first paint: the page's ground, the app's Arabic word, its name, and one
 * line that says the text is being prepared. It is shown only while the
 * database is copied, once per install and once per content update. It draws
 * no progress bar; the text is the whole page (owner decision, 0.6).
 */
@Composable
fun FirstPaint(
    title: String,
    subtitle: String,
    preparing: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    val scroll = rememberScrollState()
    Box(
        modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(scroll),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(32.dp),
        ) {
            Text(
                title,
                style = TextStyle(
                    fontFamily = Kitab,
                    fontSize = 56.sp,
                    lineHeight = 64.sp,
                    localeList = ArabicLocale,
                ),
                color = palette.ink,
            )
            Text(
                subtitle,
                style = TextStyle(
                    fontFamily = Literata,
                    fontStyle = FontStyle.Italic,
                    fontSize = 20.sp,
                    lineHeight = 28.sp,
                    localeList = EnglishLocale,
                ),
                color = palette.ink.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                preparing,
                style = uiLabel(),
                color = palette.muted,
                modifier = Modifier.padding(top = 32.dp),
            )
        }
    }
}
