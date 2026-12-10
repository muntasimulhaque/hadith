package io.github.muntasimulhaque.hadith.core

import org.junit.Assert.assertEquals
import org.junit.Test

/** A blank line is a paragraph; a single newline is only a line break (0.5). */
class ParagraphsTest {

    @Test
    fun `a blank line separates paragraphs`() {
        assertEquals(listOf("Narrated Anas:", "The Prophet said."), paragraphs("Narrated Anas:\n\nThe Prophet said."))
    }

    @Test
    fun `a single newline stays inside its paragraph`() {
        assertEquals(listOf("Narrated Abu Huraira:\nThe Prophet said."), paragraphs("Narrated Abu Huraira:\nThe Prophet said."))
    }

    @Test
    fun `empty text has no paragraphs`() {
        assertEquals(emptyList<String>(), paragraphs("\n\n"))
    }
}
