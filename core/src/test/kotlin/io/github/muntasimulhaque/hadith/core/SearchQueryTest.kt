package io.github.muntasimulhaque.hadith.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchQueryTest {

    @Test
    fun `empty text is Empty`() {
        assertEquals(SearchQuery.Empty, SearchQuery.parse("   "))
    }

    @Test
    fun `a bare number is a NumberJump and keeps its suffix`() {
        val query = SearchQuery.parse("8a") as SearchQuery.NumberJump
        assertEquals(8, query.base)
        assertEquals("a", query.suffix)
    }

    @Test
    fun `bukhari 1 is a ReferenceJump`() {
        val query = SearchQuery.parse("bukhari 1") as SearchQuery.ReferenceJump
        assertEquals(Reference(Collection.Bukhari, "1"), query.reference)
    }

    @Test
    fun `muslim 8a is a ReferenceJump with the suffix`() {
        val query = SearchQuery.parse("Muslim 8a") as SearchQuery.ReferenceJump
        assertEquals(Reference(Collection.Muslim, "8a"), query.reference)
    }

    @Test
    fun `the last token is a prefix and the others are exact`() {
        val query = SearchQuery.parse("reward deeds") as SearchQuery.Text
        assertEquals(2, query.terms.size)
        assertEquals(false, query.terms[0].prefix)
        assertEquals(true, query.terms[1].prefix)
    }

    @Test
    fun `a quoted span is one phrase`() {
        val query = SearchQuery.parse("\"reward of deeds\" now") as SearchQuery.Text
        assertEquals("reward of deeds", query.terms[0].text)
        assertTrue(query.terms[0].phrase)
    }

    @Test
    fun `a double quote in a term is doubled in the expression`() {
        val expression = SearchQuery.matchOf(listOf(SearchQuery.Term("a\"b", prefix = false)))
        assertEquals("\"a\"\"b\"", expression)
    }

    @Test
    fun `arabic tokens lose their diacritics and fold their letters`() {
        val query = SearchQuery.parse("الأَعْمَال") as SearchQuery.Text
        assertEquals("الاعمال", query.terms.first().text)
    }

    @Test
    fun `an arabic word is asked for with and without its article`() {
        val exact = SearchQuery.matchOf(listOf(SearchQuery.Term("صلاه", prefix = false)))
        assertEquals("(\"صلاه\" OR \"الصلاه\")", exact)
        val prefix = SearchQuery.matchOf(listOf(SearchQuery.Term("صلاه", prefix = true)))
        assertEquals("(صلاه* OR الصلاه*)", prefix)
    }

    @Test
    fun `the expression joins terms with AND and stars the prefix`() {
        val query = SearchQuery.parse("reward deeds") as SearchQuery.Text
        assertEquals("\"reward\" deeds*", SearchQuery.matchOf(query.terms))
    }
}
