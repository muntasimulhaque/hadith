package io.github.muntasimulhaque.hadith.core

/**
 * The two books the app carries, in the order they stand in the app and in the
 * reading: Sahih al-Bukhari, then Sahih Muslim (owner decision, 0.1).
 */
enum class Collection(val id: String) {
    Bukhari("bukhari"),
    Muslim("muslim"),
    ;

    companion object {
        /** The collection whose id is [id], or null for any other string. */
        fun fromId(id: String): Collection? = entries.firstOrNull { it.id == id }
    }
}
