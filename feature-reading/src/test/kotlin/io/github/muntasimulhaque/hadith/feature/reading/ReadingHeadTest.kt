package io.github.muntasimulhaque.hadith.feature.reading

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The running head is one centered line that wraps, and the credential stays
 * whole: a line never opens with a separator and the number is never split
 * from its word (owner decision, 1.1; 0.9 made the number a fixed end of the
 * line and cut the title instead).
 */
class ReadingHeadTest {

    @Test
    fun `the head is one string with the number whole`() {
        val head = runningHeadText(
            collection = "Sahih al-Bukhari",
            book = "Military Expeditions led by the Prophet (pbuh) (Al-Maghaazi)",
            number = "Hadith 3951",
        )
        assertTrue("the credential is whole: " + head, head.endsWith("\u00A0·\u00A0Hadith\u00A03951"))
        assertTrue("the book keeps the separator: " + head, head.contains("al-Bukhari\u00A0· Military"))
        assertTrue("the book is not cut", head.contains("(Al-Maghaazi)"))
    }

    @Test
    fun `a head with no book is the collection and the number`() {
        assertEquals(
            "Sahih Muslim\u00A0·\u00A0Hadith\u00A08a",
            runningHeadText("Sahih Muslim", null, "Hadith 8a"),
        )
    }

    @Test
    fun `a blank book is no book`() {
        assertEquals(
            "Sahih al-Bukhari\u00A0·\u00A0Hadith\u00A01",
            runningHeadText("Sahih al-Bukhari", " ", "Hadith 1"),
        )
    }
}
