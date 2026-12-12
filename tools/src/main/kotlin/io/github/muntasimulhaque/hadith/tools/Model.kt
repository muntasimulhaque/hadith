package io.github.muntasimulhaque.hadith.tools

/** One collection as a source reports it. */
data class SourceCollection(
    val id: String,
    val titleEn: String,
    val titleAr: String,
    val translator: String,
    /** What the source says it has, readable or not. */
    val totalHadith: Int = 0,
    /** What the source says it can serve today. */
    val availableHadith: Int = 0,
)

/** One inner book of a collection. */
data class SourceBook(val collection: String, val number: Int, val titleEn: String, val titleAr: String)

/**
 * One chapter (bab) of a book, with the source's own id for it.
 *
 * The introduction is the author's own opening, which the chapter endpoint
 * carries and the hadith endpoint does not. It is source text: the pipeline
 * keeps its paragraphs and edits no word (owner decision, 1.2).
 */
data class SourceChapter(
    val collection: String,
    val book: Int,
    val id: String,
    val number: Int,
    val titleEn: String,
    val titleAr: String,
    val introEn: String = "",
    val introAr: String = "",
)

/** One narration. */
data class SourceHadith(
    val collection: String,
    val number: String,
    /** Its place in its book, as the source lists it: the reading's order. */
    val ordinal: Int,
    val book: Int,
    val chapterId: String,
    val arabic: String,
    val english: String,
    val gradeEn: String?,
    val gradeAr: String?,
    val gradedBy: String?,
)

/**
 * One explanation from HadeethEnc, keyed by the source's own reference.
 *
 * The explanation is an optional layer over the reading, not a second
 * narration: the reading's Arabic and English stay Sunnah.com's, and this
 * text is shown in its own sheet, unchanged and credited (owner decision, 1.3).
 */
data class SourceExplanation(
    val id: String,
    val reference: String,
    val titleEn: String,
    val hadithEn: String,
    val explanationEn: String,
    val benefitsEn: String,
    val gradeEn: String,
    val takhrijEn: String,
    val link: String,
)

/** Everything a build writes, whichever source it read. */
data class ContentSet(
    val source: String,
    val collections: List<SourceCollection>,
    val books: List<SourceBook>,
    val chapters: List<SourceChapter>,
    val hadiths: List<SourceHadith>,
    /** Narrations the source had no readable text for, counted per collection. */
    val dropped: Map<String, Int> = emptyMap(),
    /** Optional explanations, already matched to the source's references. */
    val explanations: List<SourceExplanation> = emptyList(),
    /** The explanation workbook's own version, when one was read. */
    val explanationVersion: String = "",
)

/**
 * The number as the source writes it, with one rule for both sides.
 *
 * "8 a" is the lettered narration "8a"; "Introduction 8" is a name the source
 * gives a narration, and it keeps its space. The build and the proof call this
 * one function so they cannot disagree (owner decision, 0.1).
 */
fun sourceNumber(raw: String): String = raw.replace(Regex("(?<=\\d) (?=[a-z])"), "")

/** The hadith's number as a source writes it: 402.2 is Sunnah.com's 402b. */
fun numberFrom(value: Double): String {
    val whole = value.toLong()
    val fraction = Math.round((value - whole) * 10).toInt()
    if (fraction == 0) return whole.toString()
    return whole.toString() + ('a' + fraction).toString()
}
