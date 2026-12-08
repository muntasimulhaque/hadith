package io.github.muntasimulhaque.hadith.core

/** One narration, as the reading shows it. */
data class Hadith(
    val reference: Reference,
    val sort: Int,
    val bookNumber: Int,
    val chapterId: String,
    val inBookNumber: Int,
    val arabic: String,
    val english: String,
    val gradeEn: String?,
    val gradeAr: String?,
)

/** One of the author's chapters (the bab), in the book where it stands. */
data class Chapter(
    val collection: Collection,
    val bookNumber: Int,
    val chapterId: String,
    val number: Int,
    val titleEn: String,
    val titleAr: String,
    val sort: Int,
)

/** One of the book's inner books. */
data class Book(
    val collection: Collection,
    val number: Int,
    val titleEn: String,
    val titleAr: String,
    val firstSort: Int,
    val hadithCount: Int,
)

/** A line of the reading: a chapter's head, or a hadith. */
sealed interface ReadingItem {
    data class Heading(val chapter: Chapter) : ReadingItem
    data class Entry(val hadith: Hadith) : ReadingItem
}
