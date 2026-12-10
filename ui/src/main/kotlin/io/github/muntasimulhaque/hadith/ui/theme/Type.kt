package io.github.muntasimulhaque.hadith.ui.theme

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
 * sets the English reading and the English headings. Inter sets what the app
 * says about itself. The five steps move the hadith body only; an editorial
 * heading keeps its size at every step, so a chapter can never outgrow its
 * book. The steps are in sp, so the system font scale applies on top of them
 * (owner decision, 0.1; 0.5). The interface speaks English, and only English,
 * in this release.
 */

/** The five steps: 1 the smallest, 3 the default, 5 the largest. */
object Steps {
    val arabic = listOf(20f, 23f, 26f, 29f, 32f)
    val english = listOf(15f, 16f, 18f, 20f, 23f)

    fun index(step: Int): Int = (step - 1).coerceIn(0, 4)

    fun arabicSize(step: Int): Float = arabic[index(step)]
    fun englishSize(step: Int): Float = english[index(step)]
}

private fun cut(
    id: Int,
    weight: FontWeight,
    style: FontStyle = FontStyle.Normal,
    opsz: Float? = null,
): Font {
    val settings = buildList {
        add(FontVariation.weight(weight.weight))
        if (opsz != null) add(FontVariation.opticalSizing(opsz.sp))
    }
    return Font(
        id,
        weight,
        style,
        variationSettings = FontVariation.Settings(*settings.toTypedArray()),
    )
}

private fun literary(opsz: Float): FontFamily = FontFamily(
    cut(R.font.literata_variable, FontWeight.Normal, opsz = opsz),
    cut(R.font.literata_variable, FontWeight.Medium, opsz = opsz),
    cut(R.font.literata_variable, FontWeight.SemiBold, opsz = opsz),
    cut(R.font.literata_italic_variable, FontWeight.Normal, FontStyle.Italic, opsz = opsz),
)

/** The language a run is read in, for shaping, line breaking, and TalkBack. */
val ArabicLocale = LocaleList(Locale("ar"))
val EnglishLocale = LocaleList(Locale("en"))

val Kitab = FontFamily(cut(R.font.kitab_regular, FontWeight.Normal))

val Inter = FontFamily(
    cut(R.font.inter_variable, FontWeight.Normal, opsz = 14f),
    cut(R.font.inter_variable, FontWeight.Medium, opsz = 14f),
    cut(R.font.inter_variable, FontWeight.SemiBold, opsz = 14f),
)

/** Literata for an editorial line, at the optical size that line asks for. */
val Literata = literary(17f)

/**
 * The reading's Literata, one family per step, so the optical size follows
 * the body rather than sitting at the font's 12pt default (owner decision, 0.5).
 */
private val LiterataReading: List<FontFamily> = Steps.english.map { size -> literary(size) }

private val LiterataChapter = literary(14f)
private val LiterataSnippet = literary(14f)

private fun trim() = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None,
)

/** The hadith's Arabic, at its own leading. */
fun readingArabic(step: Int): TextStyle = TextStyle(
    fontFamily = Kitab,
    fontSize = Steps.arabicSize(step).sp,
    lineHeight = (Steps.arabicSize(step) * 1.85f).sp,
    lineHeightStyle = trim(),
    fontSynthesis = FontSynthesis.None,
    localeList = ArabicLocale,
)

/**
 * The hadith's English, at the step's own optical size. Hyphenation and the
 * paragraph line breaker are on, so a narrow phone line does not end in a
 * ragged wall. Compose ignores them where the platform has no hyphenation
 * (owner decision, 0.3).
 */
fun readingEnglish(step: Int): TextStyle = TextStyle(
    fontFamily = LiterataReading[Steps.index(step)],
    fontSize = Steps.englishSize(step).sp,
    lineHeight = (Steps.englishSize(step) * 1.5f).sp,
    lineHeightStyle = trim(),
    fontSynthesis = FontSynthesis.None,
    localeList = EnglishLocale,
    hyphens = Hyphens.Auto,
    lineBreak = LineBreak.Paragraph,
)

/**
 * The narrator's line (Narrated ...:) in the italic face Literata ships, the
 * way a printed translation sets it (owner decision, 0.3).
 */
fun readingEnglishNarrator(step: Int): TextStyle =
    readingEnglish(step).copy(fontStyle = FontStyle.Italic)

/** A book's English name: the strongest editorial voice after the rubric. */
fun bookEnglish(): TextStyle = TextStyle(
    fontFamily = Literata,
    fontSize = 17.sp,
    fontWeight = FontWeight.SemiBold,
    lineHeight = 24.sp,
    fontSynthesis = FontSynthesis.None,
    localeList = EnglishLocale,
)

/** A book's Arabic name, at the reading's own measure. */
fun bookArabic(): TextStyle = TextStyle(
    fontFamily = Kitab,
    fontSize = 24.sp,
    lineHeight = 40.sp,
    lineHeightStyle = trim(),
    fontSynthesis = FontSynthesis.None,
    localeList = ArabicLocale,
)

/** A chapter's Arabic title: one step under the book, at every text size. */
fun chapterArabic(): TextStyle = TextStyle(
    fontFamily = Kitab,
    fontSize = 20.sp,
    lineHeight = 34.sp,
    lineHeightStyle = trim(),
    fontSynthesis = FontSynthesis.None,
    localeList = ArabicLocale,
)

/** A chapter's English title: one step under the book, at every text size. */
fun chapterEnglish(): TextStyle = TextStyle(
    fontFamily = LiterataChapter,
    fontSize = 14.sp,
    fontWeight = FontWeight.Medium,
    lineHeight = 20.sp,
    fontSynthesis = FontSynthesis.None,
    localeList = EnglishLocale,
)

fun uiLabel(): TextStyle = TextStyle(
    fontFamily = Inter,
    fontSize = 14.sp,
    lineHeight = 20.sp,
    fontSynthesis = FontSynthesis.None,
    localeList = EnglishLocale,
)

fun uiLabelMedium(): TextStyle = uiLabel().copy(fontWeight = FontWeight.Medium)

fun uiMuted(): TextStyle = uiLabel().copy(fontSize = 12.sp, lineHeight = 16.sp)

fun uiTitle(): TextStyle = TextStyle(
    fontFamily = Inter,
    fontSize = 16.sp,
    fontWeight = FontWeight.Medium,
    lineHeight = 22.sp,
    fontSynthesis = FontSynthesis.None,
    localeList = EnglishLocale,
)

fun uiNumber(): TextStyle = TextStyle(
    fontFamily = Inter,
    fontSize = 12.sp,
    fontWeight = FontWeight.Medium,
    lineHeight = 16.sp,
    fontSynthesis = FontSynthesis.None,
    localeList = EnglishLocale,
)

/** A field's own line: 16sp, so the letters do not read as a caption. */
fun uiSearchField(): TextStyle = TextStyle(
    fontFamily = Inter,
    fontSize = 16.sp,
    lineHeight = 22.sp,
    fontSynthesis = FontSynthesis.None,
    localeList = EnglishLocale,
)

/** A search or saved snippet: a preview, never the reading's own size. */
fun uiSnippetArabic(): TextStyle = TextStyle(
    fontFamily = Kitab,
    fontSize = 18.sp,
    lineHeight = 30.sp,
    lineHeightStyle = trim(),
    fontSynthesis = FontSynthesis.None,
    localeList = ArabicLocale,
)

fun uiSnippetEnglish(): TextStyle = TextStyle(
    fontFamily = LiterataSnippet,
    fontSize = 14.sp,
    lineHeight = 21.sp,
    fontSynthesis = FontSynthesis.None,
    localeList = EnglishLocale,
)

/** A chapter title in a list: a label to scan, not a page to read. */
fun uiListArabic(): TextStyle = TextStyle(
    fontFamily = Kitab,
    fontSize = 18.sp,
    lineHeight = 30.sp,
    lineHeightStyle = trim(),
    fontSynthesis = FontSynthesis.None,
    localeList = ArabicLocale,
)
