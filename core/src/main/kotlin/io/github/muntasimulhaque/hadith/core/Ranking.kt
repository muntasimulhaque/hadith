package io.github.muntasimulhaque.hadith.core

/**
 * The order of the search's results.
 *
 * FTS4 has no bm25 to read on every phone the app supports, so the filter is
 * the index's and the order is here: a term found in the chapter's title
 * weighs most, then every occurrence in the text, then an early first match,
 * and a long narration pays a little for its length. A quoted phrase counts
 * as one term in the text, not as a bag of words, and an English word never
 * pays the Arabic article's rule (owner decision, 0.1; 0.4). The same
 * function orders the results on the phone and in the search gate.
 */
object Ranking {

    fun score(terms: List<SearchQuery.Term>, arabic: String, english: String, chapter: String): Int {
        if (terms.isEmpty()) return 0
        var score = 0
        val arabicWords = Normalize.words(arabic)
        val englishWords = Normalize.words(english)
        val chapterWords = Normalize.words(chapter)
        for (term in terms) {
            val arabicHits = hits(arabicWords, term)
            val englishHits = hits(englishWords, term)
            val chapterHits = hits(chapterWords, term)
            score += arabicHits * 3 + englishHits * 2 + chapterHits * 9
            if (arabicHits + englishHits > 0) {
                val first = firstStart(arabicWords, term) ?: firstStart(englishWords, term)
                if (first != null && first < 80) score += 4
            }
        }
        return score - (arabic.length + english.length) / 400
    }

    private fun hits(words: List<Normalize.Word>, term: SearchQuery.Term): Int {
        val parts = term.text.split(' ').filter { it.isNotEmpty() }
        if (parts.isEmpty() || parts.size > words.size) return 0
        var count = 0
        for (start in 0..words.size - parts.size) {
            if (matches(words, start, parts, if (term.phrase) false else term.prefix)) count++
        }
        return count
    }

    private fun firstStart(words: List<Normalize.Word>, term: SearchQuery.Term): Int? {
        val parts = term.text.split(' ').filter { it.isNotEmpty() }
        if (parts.isEmpty() || parts.size > words.size) return null
        for (start in 0..words.size - parts.size) {
            if (matches(words, start, parts, if (term.phrase) false else term.prefix)) {
                return words[start].start
            }
        }
        return null
    }

    private fun matches(
        words: List<Normalize.Word>,
        start: Int,
        parts: List<String>,
        prefix: Boolean,
    ): Boolean = parts.indices.all { offset ->
        Normalize.same(words[start + offset].text, parts[offset], prefix && offset == parts.lastIndex)
    }
}
