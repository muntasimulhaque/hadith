package io.github.muntasimulhaque.hadith.ui.theme

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

/**
 * The app's own language, applied to the composition rather than to the
 * activity: the reader's choice survives every sheet, and no language screen
 * stands before the reading (owner decision, 0.1).
 */
@Composable
fun rememberLocalizedContext(language: String): Context {
    val context = LocalContext.current
    return remember(language) {
        val tag = when (language) {
            "en" -> "en"
            "bn" -> "bn"
            else -> null
        } ?: return@remember context
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val configuration = Configuration(context.resources.configuration)
        configuration.setLocale(locale)
        configuration.setLayoutDirection(locale)
        context.createConfigurationContext(configuration)
    }
}
