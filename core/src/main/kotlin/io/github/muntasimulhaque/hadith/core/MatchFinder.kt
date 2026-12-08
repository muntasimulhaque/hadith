package io.github.muntasimulhaque.hadith.core

/** Where the searched words fell in a text, so the page can wash them. */
object MatchFinder {

    /**
     * The ranges of [text] that match [terms], in text order, never
     * overlapping. An exact term matches a whole word; a prefix term matches
     * the start of a word.
     */
    fun ranges(text: String, terms: List<SearchQuery.Term>): List<IntRange> {
        if (terms.isEmpty()) return emptyList()
        val ranges = ArrayList<IntRange>()
        for (word in Normalize.words(text)) {
            val hit = terms.any { term ->
                if (term.prefix) word.text.startsWith(term.text) else word.text == term.text
            }
            if (hit) ranges.add(word.start until word.end)
        }
        return ranges
    }
}
