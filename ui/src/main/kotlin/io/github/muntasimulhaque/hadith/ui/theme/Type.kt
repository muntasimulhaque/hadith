package io.github.muntasimulhaque.hadith.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import io.github.muntasimulhaque.hadith.ui.R

/**
 * The app's voices, and the five steps of its text.
 *
 * Kitab sets every Arabic: the hadith, the chapter's Arabic title. Literata
 * sets the English reading. Inter sets what the app says about itself. The
 * steps are in sp, so the system font scale applies on top of them (owner
 * decision, 0.1). The interface speaks English, and only English, in this
 * release.
 */

private fun cut(
    id: Int,
    weight: FontWeight,
    style: FontStyle = FontStyle.Normal,
): Font = Font(
    id,
    weight,
    style,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

/** The language a run is read in, for shaping, line breaking, and TalkBack. */
val ArabicLocale = LocaleList(Locale("ar"))
val EnglishLocale = LocaleList(Locale("en"))

val Kitab = FontFamily(cut(R.font.kitab_regular, FontWeight.Normal))
val Inter = FontFamily(
    cut(R.font.inter_variable, FontWeight.Normal),
    cut(R.font.inter_variable, FontWeight.Medium),
    cut(R.font.inter_variable, FontWeight.SemiBold),
)
val Literata = FontFamily(
    cut(R.font.literata_variable, FontWeight.Normal),
    cut(R.font.literata_variable, FontWeight.Medium),
    cut(R.font.literata_italic_variable, FontWeight.Normal, FontStyle.Italic),
)
/** The five steps: 1 the smallest, 3 the default, 5 the largest. */
object Steps {
    val arabic = listOf(20f, 23f, 26f, 29f, 32f)
    val english = listOf(15f, 16f, 18f, 20f, 23f)

    fun index(step: Int): Int = (step - 1).coerceIn(0, 4)

    fun arabicSize(step: Int): Float = arabic[index(step)]
    fun englishSize(step: Int): Float = english[index(step)]
}

private fun trim() = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None,
)

@Composable
fun readingArabic(step: Int): TextStyle = TextStyle(
    fontFamily = Kitab,
    fontSize = Steps.arabicSize(step).sp,
    lineHeight = (Steps.arabicSize(step) * 1.85f).sp,
    lineHeightStyle = trim(),
    fontSynthesis = FontSynthesis.None,
    localeList = ArabicLocale,
)

@Composable
fun readingEnglish(step: Int): TextStyle = TextStyle(
    fontFamily = Literata,
    fontSize = Steps.englishSize(step).sp,
    lineHeight = (Steps.englishSize(step) * 1.5f).sp,
    lineHeightStyle = trim(),
    fontSynthesis = FontSynthesis.None,
    localeList = EnglishLocale,
    // Hyphenation and the paragraph line breaker are on for the English, so
    // a narrow phone line does not end in a ragged wall. Compose ignores
    // them where the platform has no hyphenation (owner decision, 0.3).
    hyphens = Hyphens.Auto,
    lineBreak = LineBreak.Paragraph,
)

/**
 * The narrator's line (Narrated ...:) in the italic face Literata ships, the
 * way a printed translation sets it (owner decision, 0.3).
 */
@Composable
fun readingEnglishNarrator(step: Int): TextStyle =
    readingEnglish(step).copy(fontStyle = FontStyle.Italic)

/** A book's English name: the strongest structural voice after the rubric. */
@Composable
fun bookEnglish(): TextStyle = TextStyle(
    fontFamily = Inter,
    fontSize = 18.sp,
    fontWeight = FontWeight.SemiBold,
    lineHeight = 24.sp,
    fontSynthesis = FontSynthesis.None,
    localeList = EnglishLocale,
)

/** A book's Arabic name, at the reading's own measure. */
@Composable
fun bookArabic(step: Int): TextStyle = TextStyle(
    fontFamily = Kitab,
    fontSize = (Steps.arabicSize(step) - 2f).sp,
    lineHeight = ((Steps.arabicSize(step) - 2f) * 1.7f).sp,
    lineHeightStyle = trim(),
    fontSynthesis = FontSynthesis.None,
    localeList = ArabicLocale,
)

@Composable
fun chapterArabic(step: Int): TextStyle = TextStyle(
    fontFamily = Kitab,
    fontSize = (Steps.arabicSize(step) - 4f).sp,
    lineHeight = ((Steps.arabicSize(step) - 4f) * 1.7f).sp,
    lineHeightStyle = trim(),
    fontSynthesis = FontSynthesis.None,
    localeList = ArabicLocale,
)

@Composable
fun chapterEnglish(step: Int): TextStyle = TextStyle(
    fontFamily = Inter,
    fontSize = (Steps.englishSize(step) - 4f).sp,
    fontWeight = FontWeight.Medium,
    lineHeight = ((Steps.englishSize(step) - 4f) * 1.4f).sp,
    fontSynthesis = FontSynthesis.None,
    localeList = EnglishLocale,
)

@Composable
fun uiLabel(): TextStyle = TextStyle(
    fontFamily = Inter,
    fontSize = 14.sp,
    lineHeight = 20.sp,
    fontSynthesis = FontSynthesis.None,
    localeList = EnglishLocale,
)

@Composable
fun uiLabelMedium(): TextStyle = uiLabel().copy(fontWeight = FontWeight.Medium)

@Composable
fun uiMuted(): TextStyle = uiLabel().copy(fontSize = 12.sp, lineHeight = 16.sp)

@Composable
fun uiTitle(): TextStyle = TextStyle(
    fontFamily = Inter,
    fontSize = 16.sp,
    fontWeight = FontWeight.Medium,
    lineHeight = 22.sp,
    fontSynthesis = FontSynthesis.None,
    localeList = EnglishLocale,
)

@Composable
fun uiNumber(): TextStyle = TextStyle(
    fontFamily = Inter,
    fontSize = 12.sp,
    fontWeight = FontWeight.Medium,
    lineHeight = 16.sp,
    fontSynthesis = FontSynthesis.None,
    localeList = EnglishLocale,
)
