package io.github.muntasimulhaque.hadith.data

import io.github.muntasimulhaque.hadith.core.Book
import io.github.muntasimulhaque.hadith.core.Chapter
import io.github.muntasimulhaque.hadith.core.Collection
import io.github.muntasimulhaque.hadith.core.Hadith
import io.github.muntasimulhaque.hadith.core.Reference

/** What the reading shows, and where it stands. */
sealed interface ContentState {
    data object Loading : ContentState
    data class Ready(val contentVersion: String, val translations: List<ContentDatabase.Translation>) : ContentState
    data class Failed(val storage: Boolean) : ContentState
}

/** One search result, ready for the page. */
data class SearchHit(
    val reference: Reference,
    val chapterTitleEn: String,
    val chapterTitleAr: String,
    val arabic: String,
    val english: String,
    val bangla: String?,
    val arabicRanges: List<IntRange>,
    val englishRanges: List<IntRange>,
    val banglaRanges: List<IntRange>,
    val score: Int,
)

/** The books and chapters a reader browses. */
data class LibraryBook(val book: Book, val chapters: List<Chapter>)
