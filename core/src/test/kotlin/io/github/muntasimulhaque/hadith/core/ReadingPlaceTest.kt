package io.github.muntasimulhaque.hadith.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReadingPlaceTest {

    private fun book(number: Int) = Book(Collection.Bukhari, number, "Book $number", "كتاب", 0, 100)

    private fun chapter(book: Int, id: String) =
        Chapter(Collection.Bukhari, book, id, 1, "Chapter $id", "باب", 0)

    private fun hadith(sort: Int, book: Int, chapterId: String, inBook: Int) = Hadith(
        reference = Reference(Collection.Bukhari, sort.toString()),
        sort = sort,
        bookNumber = book,
        chapterId = chapterId,
        inBookNumber = inBook,
        arabic = "نص",
        english = "text",
        gradeEn = "Sahih",
        gradeAr = null,
    )

    @Test
    fun `a visible entry names the head above it, not the head of the window`() {
        val items = listOf(
            ReadingItem.BookHead(book(1), at = 1),
            ReadingItem.Heading(chapter(1, "1.00"), at = 1),
            ReadingItem.Entry(hadith(1, 1, "1.00", 1)),
            ReadingItem.Heading(chapter(1, "1.01"), at = 2),
            ReadingItem.Entry(hadith(2, 1, "1.01", 2)),
        )
        val place = readerPlace(items, 4)!!
        assertEquals(1, place.book?.number)
        assertEquals("1.01", place.chapter?.chapterId)
        assertEquals(2, place.inBook)
        assertEquals(0.02f, place.fraction)
    }

    @Test
    fun `a heading at the top still belongs to the entry under it`() {
        val items = listOf(
            ReadingItem.BookHead(book(1), at = 1),
            ReadingItem.Heading(chapter(1, "2.00"), at = 7),
            ReadingItem.Entry(hadith(7, 1, "2.00", 7)),
        )
        val place = readerPlace(items, 1)!!
        assertEquals("2.00", place.chapter?.chapterId)
        assertEquals(7, place.inBook)
    }

    @Test
    fun `an empty window has no place`() {
        assertNull(readerPlace(emptyList(), 0))
    }
}
