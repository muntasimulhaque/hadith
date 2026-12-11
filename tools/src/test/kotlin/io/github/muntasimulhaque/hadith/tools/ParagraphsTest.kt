package io.github.muntasimulhaque.hadith.tools

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/**
 * The source's HTML is a paragraph structure, not a line structure.
 *
 * A p is a paragraph, a br is a line break inside it, and a newline in the
 * source HTML is a wrap. The app draws a paragraph gap only for a p, so a
 * source wrap must become a space (owner decision, 0.5).
 */
class ParagraphsTest {

    private val source = ApiSources(File("."))

    @Test
    fun `a source wrap inside a paragraph becomes a space`() {
        val html = """
            <p>
             Narrated Anas:
            </p>
            <p>
             The Prophet said, "None of you will have faith till he wishes for his
             (Muslim) brother what he likes for himself."
            </p>
        """.trimIndent()
        assertEquals(
            "Narrated Anas:\n\n" +
                "The Prophet said, \"None of you will have faith till he wishes for his " +
                "(Muslim) brother what he likes for himself.\"",
            source.paragraphs(html),
        )
    }

    @Test
    fun `a br is a line break inside its paragraph`() {
        val html = "<p>Narrated Abu Huraira:<br/>The Prophet said.</p>"
        assertEquals("Narrated Abu Huraira:\nThe Prophet said.", source.paragraphs(html))
    }

    @Test
    fun `a p is a paragraph, and its text keeps its words`() {
        val html = "<p>1. A person</p><p>2. A slave &amp; a master</p>"
        assertEquals("1. A person\n\n2. A slave & a master", source.paragraphs(html))
    }

    @Test
    fun `a quran editor marker is markup and the verse stays`() {
        val html = "<p>قَالَ [quran sura=\"96\" aya_start=\"1\" aya_end=\"3\"]‏{‏اقْرَأْ بِاسْمِ رَبِّكَ‏}‏</p>"
        assertEquals("قَالَ ‏{‏اقْرَأْ بِاسْمِ رَبِّكَ‏}‏", source.paragraphs(html))
    }

    @Test
    fun `an editorial bracket in the English is the text`() {
        assertEquals("[the Prophet] said", source.paragraphs("<p>[the Prophet] said</p>"))
    }

    @Test
    fun `a book name is text, and its tags are markup`() {
        assertEquals(
            "The Book of Zuhd and Softening of Hearts",
            source.plain("The Book of <i>Zuhd</i> and Softening of Hearts"),
        )
        assertEquals("كتاب الزهد والرقائق", source.plain(" كتاب الزهد والرقائق "))
    }
}
