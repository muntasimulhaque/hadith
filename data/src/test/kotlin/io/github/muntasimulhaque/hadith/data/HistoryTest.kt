package io.github.muntasimulhaque.hadith.data

import io.github.muntasimulhaque.hadith.core.Collection
import io.github.muntasimulhaque.hadith.core.Reference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The reader's last places are a short, ordered, bounded list: the page they
 * just settled on is first, a re-read moves to the front, and the oldest falls
 * off at the cap. The page's offset is not part of the list (owner decision, 0.7).
 */
class HistoryTest {

    private fun ref(number: String, collection: Collection = Collection.Bukhari) =
        Reference(collection, number)

    @Test
    fun `a new place goes first`() {
        val current = listOf(ref("2"), ref("1"))
        assertEquals(listOf(ref("3"), ref("2"), ref("1")), historyAfter(current, ref("3")))
    }

    @Test
    fun `a re-read moves to the front once`() {
        val current = listOf(ref("3"), ref("2"), ref("1"))
        assertEquals(listOf(ref("1"), ref("3"), ref("2")), historyAfter(current, ref("1")))
    }

    @Test
    fun `the list drops its oldest place at the cap`() {
        val current = (1..20).map { ref((21 - it).toString()) }
        val next = historyAfter(current, ref("21"))
        assertEquals(HISTORY_CAP, next.size)
        assertEquals(ref("21"), next.first())
        assertEquals(ref("2"), next.last())
        assertTrue(ref("1") !in next)
    }

    @Test
    fun `a place already first is returned untouched`() {
        val current = listOf(ref("5"), ref("4"))
        assertEquals(current, historyAfter(current, ref("5")))
    }

    @Test
    fun `the two collections are distinct places`() {
        val current = listOf(ref("5", Collection.Bukhari))
        val next = historyAfter(current, ref("5", Collection.Muslim))
        assertEquals(2, next.size)
        assertEquals(ref("5", Collection.Muslim), next.first())
    }
}
