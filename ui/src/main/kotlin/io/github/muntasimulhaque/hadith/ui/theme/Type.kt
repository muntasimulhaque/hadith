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
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.muntasimulhaque.hadith.ui.R

/**
 * The app's voices, and the five steps of its text.
 *
 * Kitab sets every Arabic: the hadith, the chapter's Arabic title. Literata
 * sets the English reading, the English headings, and the sheet titles. Inter
 * sets what the app says about itself. The five steps move every line of the
 * reading, the chapter head included, because a heading that stays small while
 * the body grows becomes a caption. The steps are in sp, so the system font
 * scale applies on top of them (owner decision, 0.1; 0.5; 0.6).
 *
 * The English sits at 0.62 of the Arabic at the default step. Literata's
 * x-height is large and Kitab's is small, so 26/16 reads as a translation,
 * while 26/18 reads as a parallel text. The translation is smaller, not
 * larger, than the Arabic (owner decision, 0.6).
 *
 * The page has four vertical measures, and none of them is the same: the line
 * inside a paragraph, the paragraph, the section a chapter head opens, and the
 * language switch from the Arabic to the English. The chapter's Arabic is a
 * heading above the body, set in Kitab's Bold cut, a little larger and tighter
 * than the narration; its English is the body's size in a firmer weight. The
 * weight, the size, the color, and the air are four cues, so a heading never
 * reads as another paragraph and never becomes a caption (owner decision, 0.8;
 * 0.7).
 */

/** The five steps: 1 the smallest, 3 the default, 5 the largest. */
object Steps {
    val arabic = listOf(20f, 23f, 26f, 29f, 32f)
    val english = listOf(14f, 15f, 16f, 18f, 20f)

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

val Kitab = FontFamily(
    Font(R.font.kitab_regular, FontWeight.Normal),
    Font(R.font.kitab_bold, FontWeight.Bold),
)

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

private val LiterataSnippet = literary(14f)

private fun trim() = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None,
)

/** The hadith's Arabic, at its own leading. */
fun readingArabic(step: Int): TextStyle = TextStyle(
    fontFamily = Kitab,
    fontSize = Steps.arabicSize(step).sp,
    lineHeight = (Steps.arabicSize(step) * 1.75f).sp,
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
    lineHeight = (Steps.englishSize(step) * 1.55f).sp,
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

/**
 * A chapter's Arabic title: a heading above the body, not a step on the
 * scale. It wears the family's Bold cut, because color alone left it reading
 * as the narration in another ink. 1.12 lands between the 26 and 29 body
 * steps, so the heading never looks like the reader changed the text size,
 * while the tighter leading holds the heading together. The color and the
 * centering finish the distinction (owner decision, 0.8; 0.7).
 */
fun chapterArabic(step: Int): TextStyle = TextStyle(
    fontFamily = Kitab,
    fontSize = (Steps.arabicSize(step) * 1.12f).sp,
    fontWeight = FontWeight.Bold,
    lineHeight = (Steps.arabicSize(step) * 1.12f * 1.40f).sp,
    lineHeightStyle = trim(),
    fontSynthesis = FontSynthesis.None,
    localeList = ArabicLocale,
)

/**
 * A chapter's English title: the body's size in SemiBold. It is the same
 * heading in the other voice, so it is a little firmer, never smaller; the
 * tighter leading and the muted colour keep it under the Arabic (owner
 * decision, 0.7).
 */
fun chapterEnglish(step: Int): TextStyle = TextStyle(
    fontFamily = LiterataReading[Steps.index(step)],
    fontSize = Steps.englishSize(step).sp,
    fontWeight = FontWeight.SemiBold,
    lineHeight = (Steps.englishSize(step) * 1.35f).sp,
    lineHeightStyle = trim(),
    fontSynthesis = FontSynthesis.None,
    localeList = EnglishLocale,
)

/**
 * The page's running head: the collection and the book, then the hadith's
 * number. It is the app's voice, not the book's, so it is Inter, small and
 * letterspaced; the number is the line's teal word (owner decision, 0.7).
 */
fun runningHead(): TextStyle = TextStyle(
    fontFamily = Inter,
    fontSize = 13.sp,
    fontWeight = FontWeight.Medium,
    lineHeight = 18.sp,
    letterSpacing = 0.04.em,
    fontSynthesis = FontSynthesis.None,
    localeList = EnglishLocale,
)

/** The gap between two Arabic paragraphs, a little wider than a line's own lead. */
fun arabicParagraphGap(step: Int): TextUnit = (Steps.arabicSize(step) * 0.95f).sp

/** The gap between two English paragraphs, a little wider than a line's own lead. */
fun englishParagraphGap(step: Int): TextUnit = (Steps.englishSize(step) * 0.85f).sp

/** The breath between the Arabic and the English: the largest gap in the page. */
fun languageGap(step: Int): TextUnit = (Steps.englishSize(step) * 2.0f).sp

/** The air above a chapter head, larger than a paragraph gap. */
fun chapterTopGap(step: Int): TextUnit = (Steps.arabicSize(step) * 1.2f).sp

/** The air under a chapter head, before its first narration. */
fun chapterBottomGap(step: Int): TextUnit = (Steps.arabicSize(step) * 1.35f).sp

/** The small gap between a chapter's Arabic title and its English title. */
fun chapterLanguageGap(step: Int): TextUnit = (Steps.englishSize(step) * 0.35f).sp

/** The gap between the running head and the chapter head, or the body. */
fun runningHeadGap(step: Int): TextUnit = (Steps.arabicSize(step) * 1.2f).sp

fun uiLabel(): TextStyle = TextStyle(
    fontFamily = Inter,
    fontSize = 15.sp,
    lineHeight = 21.sp,
    fontSynthesis = FontSynthesis.None,
    localeList = EnglishLocale,
)

fun uiLabelMedium(): TextStyle = uiLabel().copy(fontWeight = FontWeight.Medium)

fun uiMuted(): TextStyle = uiLabel().copy(fontSize = 13.sp, lineHeight = 18.sp)

/** A row's name: a little firmer than a label, a little smaller than a title. */
fun uiRowTitle(): TextStyle = uiLabel().copy(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)

fun uiTitle(): TextStyle = TextStyle(
    fontFamily = literary(20f),
    fontSize = 20.sp,
    fontWeight = FontWeight.SemiBold,
    lineHeight = 26.sp,
    fontSynthesis = FontSynthesis.None,
    localeList = EnglishLocale,
)

fun uiNumber(): TextStyle = TextStyle(
    fontFamily = Inter,
    fontSize = 13.sp,
    fontWeight = FontWeight.Medium,
    lineHeight = 18.sp,
    fontFeatureSettings = "tnum",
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
    fontSize = 19.sp,
    lineHeight = 31.sp,
    lineHeightStyle = trim(),
    fontSynthesis = FontSynthesis.None,
    localeList = ArabicLocale,
)

fun uiSnippetEnglish(): TextStyle = TextStyle(
    fontFamily = LiterataSnippet,
    fontSize = 14.sp,
    lineHeight = 20.sp,
    fontSynthesis = FontSynthesis.None,
    localeList = EnglishLocale,
)

/** A chapter title in a list: a label to scan, not a page to read. */
fun uiListArabic(): TextStyle = TextStyle(
    fontFamily = Kitab,
    fontSize = 17.sp,
    lineHeight = 28.sp,
    lineHeightStyle = trim(),
    fontSynthesis = FontSynthesis.None,
    localeList = ArabicLocale,
)
