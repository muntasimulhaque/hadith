package io.github.muntasimulhaque.hadith.core

import org.junit.Assert.assertEquals
import org.junit.Test

/** A title search answers a word, a prefix, and every word of the query. */
class TitleMatchTest {

    private fun <T> titled(value: T, title: String): Pair<T, List<Normalize.Word>> =
        value to Normalize.words(title)

    private val books = listOf(
        titled(Book(Collection.Bukhari, 1, "Revelation", "بدء الوحي", 1, 7), "Revelation بدء الوحي 1"),
        titled(Book(Collection.Bukhari, 2, "Belief", "الإيمان", 8, 30), "Belief الإيمان 2"),
        titled(Book(Collection.Muslim, 1, "Faith", "الإيمان", 1, 20), "Faith الإيمان 1"),
    )

    private val chapters = listOf(
        titled(
            Chapter(Collection.Bukhari, 1, "1.00", 1, "How the Divine Revelation started", "باب كيف كان بدء الوحي", 1, "1"),
            "Revelation How the Divine Revelation started باب كيف كان بدء الوحي 1",
        ),
        titled(
            Chapter(Collection.Bukhari, 2, "2.00", 1, "The book of faith", "باب الإيمان", 8, "8"),
            "Belief The book of faith باب الإيمان 1",
        ),
        titled(
            Chapter(Collection.Muslim, 1, "1.00", 1, "Explaining faith", "باب بيان الإيمان", 1, "1"),
            "Faith Explaining faith باب بيان الإيمان 1",
        ),
    )

    @Test
    fun `a book answers its title and a prefix`() {
        assertEquals(listOf(books[0].first), titleMatches(books, "reve"))
        assertEquals(listOf(books[1].first), titleMatches(books, "bel"))
    }

    @Test
    fun `a chapter answers its book, its title, and its Arabic`() {
        assertEquals(listOf(chapters[0].first), titleMatches(chapters, "divine"))
        assertEquals(listOf(chapters[1].first), titleMatches(chapters, "belief faith"))
        assertEquals(listOf(chapters[2].first), titleMatches(chapters, "بيان"))
    }

    @Test
    fun `no words is no title`() {
        assertEquals(emptyList<Book>(), titleMatches(books, " "))
        assertEquals(emptyList<Chapter>(), titleMatches(chapters, ""))
    }
}
