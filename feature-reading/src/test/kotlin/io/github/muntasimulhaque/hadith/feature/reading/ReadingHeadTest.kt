package io.github.muntasimulhaque.hadith.feature.reading

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The running head is one centered line that wraps, and the citation and the
 * locator stay whole: the citation does not split at the collection's number,
 * a line never opens with a separator, and the locator is never cut
 * (owner decision, 1.4; 1.1).
 */
class ReadingHeadTest {

    @Test
    fun `the head is one string, the citation first and whole`() {
        val head = runningHeadText(
            collection = "Sahih al-Bukhari",
            book = "Military Expeditions led by the Prophet (pbuh) (Al-Maghaazi)",
            number = "3951",
            locator = "Book 64, Hadith 278",
        )
        assertTrue("the citation is whole: " + head, head.startsWith("Sahih al-Bukhari\u00A03951"))
        assertTrue("the book keeps the separator: " + head, head.contains("3951\u00A0· Military"))
        assertTrue("the book is not cut", head.contains("(Al-Maghaazi)"))
        assertTrue("the locator is whole: " + head, head.endsWith("\u00A0(Book\u00A064,\u00A0Hadith\u00A0278)"))
    }

    @Test
    fun `a head with no book is the citation and the locator`() {
        assertEquals(
            "Sahih Muslim\u00A08a\u00A0(Book\u00A01,\u00A0Hadith\u00A01)",
            runningHeadText("Sahih Muslim", null, "8a", "Book 1, Hadith 1"),
        )
    }

    @Test
    fun `a blank book is no book`() {
        assertEquals(
            "Sahih al-Bukhari\u00A01\u00A0(Book\u00A01,\u00A0Hadith\u00A01)",
            runningHeadText("Sahih al-Bukhari", " ", "1", "Book 1, Hadith 1"),
        )
    }

    @Test
    fun `the introduction is a narration, not book zero`() {
        assertEquals(
            "Sahih Muslim\u00A01\u00A0· Introduction\u00A0(Narration\u00A01)",
            runningHeadText("Sahih Muslim", "Introduction", "1", "Narration 1"),
        )
    }
}
