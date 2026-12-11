package io.github.muntasimulhaque.hadith.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A snippet shows the words a search found, not the top of a long hadith (0.5). */
class SnippetWindowTest {

    private val text = "Narrated Abu Huraira:\n\nAllah's Messenger said that mercy is divided\ninto one hundred parts."

    @Test
    fun `the window begins near the found word, not at the top`() {
        val start = text.indexOf("mercy")
        val window = snippetWindow(text, listOf(start until start + 5), lead = 12)
        assertTrue(window.text.length < text.length)
        assertEquals("mercy", window.text.substring(window.ranges.first()))
    }

    @Test
    fun `a paragraph gap inside the window is one space`() {
        val window = snippetWindow(text, emptyList())
        assertTrue(!window.text.contains("\n"))
        assertTrue(!window.text.contains("  "))
    }

    @Test
    fun `a range moves with the letters it names`() {
        val start = text.indexOf("one hundred")
        val window = snippetWindow(text, listOf(start until start + 11), lead = 20)
        assertEquals("one hundred", window.text.substring(window.ranges.single()))
    }

    @Test
    fun `a window that starts in the middle opens with an ellipsis`() {
        val start = text.indexOf("mercy")
        val window = snippetWindow(text, listOf(start until start + 5), lead = 8)
        assertTrue("the excerpt says it is not the beginning: " + window.text, window.text.startsWith("… "))
        assertEquals("mercy", window.text.substring(window.ranges.first()))
    }

    @Test
    fun `a text with no found word is returned whole and collapsed`() {
        val window = snippetWindow(text, emptyList())
        assertEquals(text.replace("\n", " ").replace("  ", " "), window.text)
        assertTrue(window.ranges.isEmpty())
    }
}
