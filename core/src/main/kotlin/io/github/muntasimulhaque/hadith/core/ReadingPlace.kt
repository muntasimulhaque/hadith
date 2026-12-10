package io.github.muntasimulhaque.hadith.core

/**
 * Where the reader stands in the book: the book, the chapter, and the
 * narration's place in the book.
 *
 * It is read from the first item the reader can see, never from the head of
 * the loaded window: a window can begin hundreds of narrations above the
 * page, and a bar that names that chapter is lying (owner decision, 0.4).
 */
data class ReaderPlace(
    val book: Book?,
    val chapter: Chapter?,
    val inBook: Int,
) {
    /** The chapter's English name when it has one, else its Arabic name. */
    val chapterTitle: String
        get() = chapter?.let { if (it.titleEn.isNotBlank()) it.titleEn else it.titleAr }.orEmpty()

    /** How far into the book the narration stands, from 0 to 1. */
    val fraction: Float
        get() {
            val total = book?.hadithCount ?: 0
            if (total <= 0) return 0f
            return (inBook.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        }
}

/**
 * The place of the first narration at or after [firstVisibleIndex].
 *
 * A heading or a book head can be the first visible line; the reader still
 * stands at the narration under it, and the nearest head above that narration
 * names the book and the chapter.
 */
fun readerPlace(items: List<ReadingItem>, firstVisibleIndex: Int): ReaderPlace? {
    if (items.isEmpty()) return null
    val start = firstVisibleIndex.coerceIn(0, items.lastIndex)
    val entryIndex = (start until items.size).firstOrNull { items[it] is ReadingItem.Entry }
        ?: (start downTo 0).firstOrNull { items[it] is ReadingItem.Entry }
        ?: return null
    val entry = items[entryIndex] as ReadingItem.Entry
    val before = items.subList(0, entryIndex + 1)
    return ReaderPlace(
        book = before.filterIsInstance<ReadingItem.BookHead>().lastOrNull()?.book,
        chapter = before.filterIsInstance<ReadingItem.Heading>().lastOrNull()?.chapter,
        inBook = entry.hadith.inBookNumber,
    )
}
