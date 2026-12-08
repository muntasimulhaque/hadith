package io.github.muntasimulhaque.hadith.core

import org.junit.Assert.assertEquals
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
        assertNull(Reference.parse("bukhari:x"))
    }

    @Test
    fun `the base number and suffix of 8a are 8 and a`() {
        val reference = Reference(Collection.Muslim, "8a")
        assertEquals(8, reference.baseNumber)
        assertEquals("a", reference.suffix)
    }
}
