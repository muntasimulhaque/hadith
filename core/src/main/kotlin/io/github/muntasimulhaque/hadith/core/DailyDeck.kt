package io.github.muntasimulhaque.hadith.core

/**
 * The daily hadith's deck.
 *
 * Every hadith short enough to fit a notification, shuffled by a fixed seed
 * and dealt by the day number, so nothing about it is stored and every reader
 * reads the same hadith on the same day. A pass deals every card once; the
 * next pass reshuffles (owner decision, 0.1).
 */
class DailyDeck(private val cards: List<Int>) {

    val size: Int get() = cards.size

    /** The card of [day], where day is an epoch day in the reader's zone. */
    fun card(day: Long): Int {
        if (cards.isEmpty()) return -1
        val pass = Math.floorDiv(day, size.toLong())
        val index = Math.floorMod(day, size.toLong()).toInt()
        return deck(pass)[index]
    }

    private fun deck(pass: Long): IntArray {
        val indices = IntArray(size) { it }
        val random = XorShift(SEED + pass)
        for (i in size - 1 downTo 1) {
            val j = random.nextInt(i + 1)
            val t = indices[i]
            indices[i] = indices[j]
            indices[j] = t
        }
        return IntArray(size) { cards[indices[it]] }
    }

    /** A small deterministic generator: the same seed deals the same order. */
    private class XorShift(seed: Long) {
        private var state = if (seed == 0L) 0x9E3779B97F4A7C15uL.toLong() else seed

        fun nextInt(bound: Int): Int {
            state = state xor (state shl 13)
            state = state xor (state ushr 7)
            state = state xor (state shl 17)
            return Math.floorMod(state, bound.toLong()).toInt()
        }
    }

    companion object {
        /** The day the deck was drawn, 9 December 2026. */
        const val SEED = 20261209L

        /** The longest text either side of a card, in code points. */
        const val MAX_TEXT = 320

        /** True when a hadith is short enough to be dealt. */
        fun fits(arabic: String, english: String): Boolean =
            arabic.codePointCount(0, arabic.length) <= MAX_TEXT &&
                english.isNotEmpty() &&
                english.codePointCount(0, english.length) <= MAX_TEXT
    }
}
