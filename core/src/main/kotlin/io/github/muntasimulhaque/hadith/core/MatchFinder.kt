package io.github.muntasimulhaque.hadith.core

/** Where the searched words fell in a text, so the page can wash them. */
object MatchFinder {

    /**
     * The ranges of [text] that match [terms], in text order, never
     * overlapping. An exact term matches a whole word; a prefix term matches
     * the start of a word; a quoted term matches its words together.
     */
    fun ranges(text: String, terms: List<SearchQuery.Term>): List<IntRange> {
        if (terms.isEmpty()) return emptyList()
        val words = Normalize.words(text)
        val ranges = ArrayList<IntRange>()
        for (term in terms) {
            val parts = term.text.split(' ').filter { it.isNotEmpty() }
            if (parts.isEmpty() || parts.size > words.size) continue
            for (start in 0..words.size - parts.size) {
                if (matches(words, start, parts, if (term.phrase) false else term.prefix)) {
                    ranges.add(words[start].start until words[start + parts.lastIndex].end)
                }
            }
        }
        return merge(ranges)
    }

    private fun matches(
        words: List<Normalize.Word>,
        start: Int,
        parts: List<String>,
        prefix: Boolean,
    ): Boolean = parts.indices.all { offset ->
        Normalize.same(words[start + offset].text, parts[offset], prefix && offset == parts.lastIndex)
    }

    private fun merge(ranges: List<IntRange>): List<IntRange> {
        if (ranges.size < 2) return ranges
        val sorted = ranges.sortedBy { it.first }
        val merged = ArrayList<IntRange>(sorted.size)
        for (range in sorted) {
            val last = merged.lastOrNull()
            if (last != null && range.first <= last.last + 1) {
                merged[merged.lastIndex] = last.first..maxOf(last.last, range.last)
            } else {
                merged.add(range)
            }
        }
        return merged
    }
}
