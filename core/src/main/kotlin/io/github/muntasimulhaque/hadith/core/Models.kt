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
    /** The number of the chapter's first narration, when the source gave one. */
    val firstNumber: String = "",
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

/** Where a chapter stands: its id is unique only inside its book (AGENTS.md, Traps). */
data class ChapterPlace(val book: Int, val id: String)

val Chapter.place: ChapterPlace get() = ChapterPlace(bookNumber, chapterId)
val Hadith.place: ChapterPlace get() = ChapterPlace(bookNumber, chapterId)

/** True when the source gave the chapter no Arabic title: a bare bab. */
val Chapter.bareArabic: Boolean get() = titleAr.trim() == "باب"

/** True when the source gave the chapter no English title: the book's own name. */
val Chapter.bareEnglish: Boolean get() = titleEn.trim() == "Book $bookNumber"
