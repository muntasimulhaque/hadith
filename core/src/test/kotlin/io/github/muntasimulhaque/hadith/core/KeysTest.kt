package io.github.muntasimulhaque.hadith.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class KeysTest {

    @Test
    fun `a heading's key names where it falls, not only its chapter`() {
        val chapter = Chapter(Collection.Bukhari, 2, "2.00", 2, "Belief", "الإيمان", 7)
        val first = ReadingItem.Heading(chapter, at = 7)
        val resumed = ReadingItem.Heading(chapter, at = 400)
        assertNotEquals(first.key, resumed.key)
        assertEquals("h:bukhari:7", first.key)
        assertEquals("h:bukhari:400", resumed.key)
    }

    @Test
    fun `the same chapter id in two books has two different keys`() {
        val inBook2 = Chapter(Collection.Bukhari, 2, "2.00", 2, "Belief", "الإيمان", 7)
        val inBook3 = Chapter(Collection.Bukhari, 3, "2.00", 2, "Knowledge", "العلم", 58)
        assertNotEquals(
            ReadingItem.Heading(inBook2, at = 7).key,
            ReadingItem.Heading(inBook3, at = 58).key,
        )
    }
}
