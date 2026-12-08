package io.github.muntasimulhaque.hadith.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyDeckTest {

    private val cards = (0 until 40).toList()

    @Test
    fun `the same day deals the same card`() {
        assertEquals(DailyDeck(cards).card(20_000), DailyDeck(cards).card(20_000))
    }

    @Test
    fun `a pass deals every card once`() {
        val deck = DailyDeck(cards)
        val dealt = (0 until cards.size).map { deck.card(20_000L + it) }.toSet()
        assertEquals(cards.size, dealt.size)
    }

    @Test
    fun `the next pass deals a different order`() {
        val deck = DailyDeck(cards)
        val first = (0 until cards.size).map { deck.card(20_000L + it) }
        val second = (0 until cards.size).map { deck.card(20_000L + cards.size + it) }
        assertNotEquals(first, second)
        assertEquals(first.toSet(), second.toSet())
    }

    @Test
    fun `a card fits a notification`() {
        assertTrue(DailyDeck.fits("حَدَّثَنَا", "Narrated"))
        assertTrue(!DailyDeck.fits("ا".repeat(DailyDeck.MAX_TEXT + 1), "Narrated"))
        assertTrue(!DailyDeck.fits("حَدَّثَنَا", ""))
    }
}
