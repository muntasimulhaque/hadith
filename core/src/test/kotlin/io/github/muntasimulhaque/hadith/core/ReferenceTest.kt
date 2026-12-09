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
}
