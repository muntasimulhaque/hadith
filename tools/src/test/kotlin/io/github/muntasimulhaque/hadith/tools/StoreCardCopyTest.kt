package io.github.muntasimulhaque.hadith.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The store cards and the listing say the same words.
 *
 * A card's headline and its alt text are store copy, and a second copy of them
 * in the tool would drift from the listing a reader actually sees. The table
 * in `play-store/listing.md` is the one record, and this test holds the card
 * sheet to it (owner decision, 1.1).
 */
class StoreCardCopyTest {

    private val root = File(System.getProperty("user.dir")).let {
        if (it.name == "tools") it.parentFile else it
    }

    @Test
    fun `every card is the listing's row`() {
        val rows = File(root, "play-store/listing.md").readLines()
            .filter { it.startsWith("| 0") }
            .map { line -> line.split("|").map { it.trim() } }
        assertEquals("the listing carries the eight cards", StoreCards.cards.size, rows.size)
        StoreCards.cards.forEachIndexed { index, card ->
            assertEquals("the frame name", card.frame, rows[index][1])
            assertEquals("the headline", card.headline, rows[index][2])
            assertEquals("the alt text", card.alt, rows[index][3])
        }
    }

    @Test
    fun `the three forms are the store's own sizes`() {
        assertEquals(1080, StoreCards.Form.Phone.width)
        assertEquals(2280, StoreCards.Form.Phone.height)
        assertEquals(1200, StoreCards.Form.Tablet7.width)
        assertEquals(1920, StoreCards.Form.Tablet7.height)
        assertEquals(1800, StoreCards.Form.Tablet10.width)
        assertEquals(2560, StoreCards.Form.Tablet10.height)
    }

    @Test
    fun `the first card carries the quiet line and the night card is the night page`() {
        assertEquals("Offline. No ads. No account.", StoreCards.cards.first().sub)
        StoreCards.cards.drop(1).forEach { assertNull(it.sub) }
        assertEquals(StoreCards.Face.Night, StoreCards.cards.single { it.frame == "07-night" }.face)
        assertTrue(StoreCards.cards.filter { it.frame != "07-night" }.all { it.face == StoreCards.Face.Paper })
    }
}
