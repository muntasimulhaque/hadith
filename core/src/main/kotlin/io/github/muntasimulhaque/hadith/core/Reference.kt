package io.github.muntasimulhaque.hadith.core

/**
 * A hadith's reference: the collection, a colon, and the number.
 *
 * The number is the source's own, kept as a string because it carries letters:
 * Sahih Muslim runs from 1 to 3033 with a, b, c and more on a number that
 * carries several narrations, and Sahih al-Bukhari has a few (`402b`). A
 * reference is what a saved hadith and the reading position store, and it is
 * the app's only way to name a hadith (owner decision, 0.1).
 */
data class Reference(val collection: Collection, val number: String) {

    /** The leading digits of [number] as a number, or 0 when it has none. */
    val baseNumber: Int
        get() = number.takeWhile { it.isDigit() }.toIntOrNull() ?: 0

    /** The letters after the digits, or the empty string. */
    val suffix: String
        get() = number.dropWhile { it.isDigit() }

    override fun toString(): String = "${collection.id}:$number"

    companion object {
        /** Parses `bukhari:1`, `muslim:8a`, and nothing else. */
        fun parse(text: String): Reference? {
            val colon = text.indexOf(':')
            if (colon <= 0) return null
            val collection = Collection.fromId(text.substring(0, colon)) ?: return null
            val number = text.substring(colon + 1)
            if (number.isEmpty()) return null
            if (!number.first().isDigit() && !number.first().isLetter()) return null
            if (!number.all { it.isDigit() || it.isLetter() || it == ' ' }) return null
            return Reference(collection, number)
        }
    }
}
