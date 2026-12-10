package io.github.muntasimulhaque.hadith.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JoinTest {

    private fun book(number: Int) = Book(Collection.Bukhari, number, "Book $number", "كتاب", 0, 10)

    private fun chapter(book: Int, id: String, sort: Int) =
        Chapter(Collection.Bukhari, book, id, 1, "Chapter $id", "باب", sort)

    private fun hadith(sort: Int, book: Int, chapterId: String) = Hadith(
        reference = Reference(Collection.Bukhari, sort.toString()),
        sort = sort,
        bookNumber = book,
        chapterId = chapterId,
        inBookNumber = sort + 1,
        arabic = "نص",
        english = "text",
        gradeEn = "Sahih",
        gradeAr = null,
    )

    @Test
    fun `a page that ends inside a chapter drops that chapter's head from the next page`() {
        val head = ReadingItem.Heading(chapter(2, "2.00", 7), at = 7)
        val older = listOf(
            ReadingItem.BookHead(book(2), at = 7),
            head,
            ReadingItem.Entry(hadith(7, 2, "2.00")),
            ReadingItem.Entry(hadith(8, 2, "2.00")),
        )
        val newer = listOf(
            ReadingItem.Heading(chapter(2, "2.00", 7), at = 7),
            ReadingItem.Entry(hadith(9, 2, "2.00")),
        )
        val joined = joinWindows(older, newer)
        assertEquals(1, joined.filterIsInstance<ReadingItem.Heading>().size)
        assertEquals(3, joined.filterIsInstance<ReadingItem.Entry>().size)
    }

    @Test
    fun `a page that ends in another chapter keeps the next page's heads`() {
        val older = listOf(
            ReadingItem.Entry(hadith(7, 2, "2.00")),
            ReadingItem.Entry(hadith(8, 2, "2.00")),
        )
        val newer = listOf(
            ReadingItem.Heading(chapter(2, "3.00", 9), at = 9),
            ReadingItem.Entry(hadith(9, 2, "3.00")),
        )
        val joined = joinWindows(older, newer)
        assertEquals(1, joined.filterIsInstance<ReadingItem.Heading>().size)
        assertEquals(9, (joined.last() as ReadingItem.Entry).hadith.sort)
    }

    @Test
    fun `a resumed chapter keeps its second head`() {
        val older = listOf(
            ReadingItem.Heading(chapter(65, "18.01", 100), at = 100),
            ReadingItem.Entry(hadith(100, 65, "18.01")),
            ReadingItem.Heading(chapter(65, "18.02", 101), at = 101),
            ReadingItem.Entry(hadith(101, 65, "18.02")),
        )
        val newer = listOf(
            ReadingItem.Heading(chapter(65, "18.01", 102), at = 102),
            ReadingItem.Entry(hadith(102, 65, "18.01")),
        )
        val joined = joinWindows(older, newer)
        assertEquals(3, joined.filterIsInstance<ReadingItem.Heading>().size)
        assertTrue(joined.filterIsInstance<ReadingItem.Heading>().any { it.at == 102 })
    }

    @Test
    fun `a book head is dropped only when the book continues`() {
        val older = listOf(ReadingItem.Entry(hadith(7, 2, "2.00")))
        val sameBook = joinWindows(
            older,
            listOf(
                ReadingItem.BookHead(book(2), at = 7),
                ReadingItem.Entry(hadith(8, 2, "2.00")),
            ),
        )
        assertEquals(0, sameBook.filterIsInstance<ReadingItem.BookHead>().size)

        val nextBook = joinWindows(
            older,
            listOf(
                ReadingItem.BookHead(book(3), at = 58),
                ReadingItem.Entry(hadith(58, 3, "1.00")),
            ),
        )
        assertEquals(1, nextBook.filterIsInstance<ReadingItem.BookHead>().size)
    }
    @Test
    fun `joining the same page twice keeps one of every key`() {
        val older = listOf(
            ReadingItem.BookHead(book(2), at = 7),
            ReadingItem.Heading(chapter(2, "2.00", 7), at = 7),
            ReadingItem.Entry(hadith(7, 2, "2.00")),
        )
        val newer = listOf(
            ReadingItem.Heading(chapter(2, "2.00", 7), at = 7),
            ReadingItem.Entry(hadith(8, 2, "2.00")),
        )
        val once = joinWindows(older, newer)
        val twice = joinWindows(once, newer)
        assertEquals(once, twice)
        assertEquals(once.size, twice.map { it.key }.distinct().size)
    }
}
