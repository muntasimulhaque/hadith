package io.github.muntasimulhaque.hadith.feature.browse

import io.github.muntasimulhaque.hadith.core.Book
import io.github.muntasimulhaque.hadith.core.Chapter
import io.github.muntasimulhaque.hadith.core.Collection
import org.junit.Assert.assertEquals
import org.junit.Test

class BrowseFilterTest {

    private val chapters = listOf(
        Chapter(Collection.Bukhari, 2, "2.00", 1, "The book of faith", "الإيمان", 0),
        Chapter(Collection.Bukhari, 4, "4.00", 2, "Ablution", "الوضوء", 10),
    )
    private val books = mapOf(2 to "Belief", 4 to "Ablution")
    private val shelf = listOf(
        Book(Collection.Bukhari, 2, "Belief", "الإيمان", 0, 1234),
        Book(Collection.Bukhari, 4, "Ablution", "الوضوء", 10, 120),
    )

    @Test
    fun `a book's own words find it`() {
        assertEquals(listOf(2), filterBooks(shelf, "belief").map { it.number })
        assertEquals(listOf(4), filterBooks(shelf, "ablution").map { it.number })
    }

    @Test
    fun `a book's name finds its chapters`() {
        val shown = filterChapters(chapters, books, "belief")
        assertEquals(1, shown.size)
        assertEquals("2.00", shown.first().chapterId)
    }

    @Test
    fun `a chapter's own words still find it`() {
        assertEquals(listOf("4.00"), filterChapters(chapters, books, "ablution").map { it.chapterId })
    }
}
