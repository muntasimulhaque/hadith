package io.github.muntasimulhaque.hadith.tools

/** One collection as a source reports it. */
data class SourceCollection(val id: String, val titleEn: String, val titleAr: String, val translator: String)

/** One inner book of a collection. */
data class SourceBook(val collection: String, val number: Int, val titleEn: String, val titleAr: String)

/** One chapter (bab) of a book, with the source's own id for it. */
data class SourceChapter(
    val collection: String,
    val book: Int,
    val id: String,
    val number: Int,
    val titleEn: String,
    val titleAr: String,
)

/** One narration. */
data class SourceHadith(
    val collection: String,
    val number: String,
    val book: Int,
    val chapterId: String,
    val arabic: String,
    val english: String,
    val gradeEn: String?,
    val gradeAr: String?,
    val gradedBy: String?,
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
)

/** The hadith's number as a source writes it: 402.2 is Sunnah.com's 402b. */
fun numberFrom(value: Double): String {
    val whole = value.toLong()
    val fraction = Math.round((value - whole) * 10).toInt()
    if (fraction == 0) return whole.toString()
    return whole.toString() + ('a' + fraction).toString()
}
