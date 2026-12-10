package io.github.muntasimulhaque.hadith.core

/**
 * Joins an older window and a newer one so that a book's head or a chapter's
 * head appears once, where it begins. The newer window always opens with the
 * heads of its first hadith; when the older window already stands inside that
 * book and chapter, those heads are dropped (owner decision, 0.3).
 */
fun joinWindows(older: List<ReadingItem>, newer: List<ReadingItem>): List<ReadingItem> {
    if (older.isEmpty()) return newer
    val last = older.lastOrNull { it is ReadingItem.Entry } as? ReadingItem.Entry
        ?: return (older + newer).distinctBy { it.key }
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
    // A page can be loaded twice by two quick scrolls. The head logic above
    // removes the repeated heads; this removes the repeated entries, so the
    // same window joined twice is still one list with unique keys (0.4).
    val present = older.mapTo(HashSet()) { it.key }
    return older + newer.drop(cut).filterNot { it.key in present }
}
