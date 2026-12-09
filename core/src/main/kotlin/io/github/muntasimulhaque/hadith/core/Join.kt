package io.github.muntasimulhaque.hadith.core

/**
 * Joins an older window and a newer one so that a book's head or a chapter's
 * head appears once, where it begins. The newer window always opens with the
 * heads of its first hadith; when the older window already stands inside that
 * book and chapter, those heads are dropped (owner decision, 0.3).
 */
fun joinWindows(older: List<ReadingItem>, newer: List<ReadingItem>): List<ReadingItem> {
    val last = older.lastOrNull { it is ReadingItem.Entry } as? ReadingItem.Entry
        ?: return older + newer
    var cut = 0
    for (item in newer) {
        val same = when (item) {
            is ReadingItem.BookHead -> item.book.collection == last.hadith.reference.collection &&
                item.book.number == last.hadith.bookNumber
            is ReadingItem.Heading -> item.chapter.place == last.hadith.place
            is ReadingItem.Entry -> break
        }
        if (!same) break
        cut++
    }
    return older + newer.drop(cut)
}
