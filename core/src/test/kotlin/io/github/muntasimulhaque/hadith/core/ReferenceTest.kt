package io.github.muntasimulhaque.hadith.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ReferenceTest {

    @Test
    fun `a reference round trips through its string`() {
        val reference = Reference(Collection.Muslim, "8a")
        assertEquals("muslim:8a", reference.toString())
        assertEquals(reference, Reference.parse("muslim:8a"))
    }

    @Test
    fun `a number with a comma, a slash, or a hyphen is a reference`() {
        assertEquals(
            Reference(Collection.Bukhari, "1008, 1009"),
            Reference.parse("bukhari:1008, 1009"),
        )
        assertEquals(
            Reference(Collection.Muslim, "2769a, b"),
            Reference.parse("muslim:2769a, b"),
        )
        assertEquals(
            Reference(Collection.Muslim, "1697/1698a"),
            Reference.parse("muslim:1697/1698a"),
        )
        assertEquals(
            Reference(Collection.Bukhari, "5709-5712"),
            Reference.parse("bukhari:5709-5712"),
        )
        for (text in listOf("bukhari:1008, 1009", "muslim:2769a, b", "muslim:1697/1698a", "bukhari:5709-5712")) {
            assertEquals(text, Reference.parse(text)?.toString())
        }
    }

    @Test
    fun `a malformed reference parses to null`() {
        assertNull(Reference.parse("muslim"))
        assertNull(Reference.parse(":1"))
        assertNull(Reference.parse("other:1"))
        assertNull(Reference.parse("bukhari:"))
        assertNull(Reference.parse("bukhari:1:2"))
    }

    @Test
    fun `a narration the source names rather than numbers is a reference too`() {
        // Sunnah.com labels most of Muslim's introduction "Introduction 8".
        val named = Reference.parse("muslim:Introduction 8")
        assertNotNull(named)
        assertEquals("Introduction 8", named!!.number)
        assertEquals(0, named.baseNumber)
        assertEquals("muslim:Introduction 8", named.toString())
    }

    @Test
    fun `the base number and suffix of 8a are 8 and a`() {
        val reference = Reference(Collection.Muslim, "8a")
        assertEquals(8, reference.baseNumber)
        assertEquals("a", reference.suffix)
    }
    @Test
    fun `a combined number names each of its numbers`() {
        assertEquals(listOf("299", "300", "301"), Reference.aliases("299, 300, 301"))
        assertEquals(listOf("1206b", "1206c"), Reference.aliases("1206b,c"))
        assertEquals(listOf("2769a", "2769b"), Reference.aliases("2769a, b"))
        assertEquals(listOf("1697", "1698a"), Reference.aliases("1697/1698a"))
        assertEquals(listOf("5709", "5710", "5711", "5712"), Reference.aliases("5709-5712"))
        assertEquals(emptyList<String>(), Reference.aliases("1"))
    }

    @Test
    fun `an absurd reference is refused instead of stored`() {
        assertEquals(null, Reference.parse("bukhari:" + "1".repeat(65)))
    }
}
