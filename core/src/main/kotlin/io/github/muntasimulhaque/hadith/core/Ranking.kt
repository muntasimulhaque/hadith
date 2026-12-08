package io.github.muntasimulhaque.hadith.core

/**
 * The order of the search's results.
 *
 * FTS4 has no bm25 to read on every phone the app supports, so the filter is
 * the index's and the order is here: a term found in the chapter's title
 * weighs most, then every occurrence in the text, then an early first match,
 * and a long narration pays a little for its length. The same function orders
 * the results on the phone and in the search gate (owner decision, 0.1).
 */
object Ranking {

    fun score(terms: List<SearchQuery.Term>, arabic: String, english: String, chapter: String): Int {
        if (terms.isEmpty()) return 0
        var score = 0
        val arabicWords = Normalize.words(arabic)
        val englishWords = Normalize.words(english)
        val chapterWords = Normalize.words(chapter)
        for (term in terms) {
            val arabicHits = arabicWords.count { matches(it.text, term) }
            val englishHits = englishWords.count { matches(it.text, term) }
            val chapterHits = chapterWords.count { matches(it.text, term) }
            score += arabicHits * 3 + englishHits * 2 + chapterHits * 9
            if (arabicHits + englishHits > 0) {
                val first = arabicWords.firstOrNull { matches(it.text, term) }
                    ?: englishWords.firstOrNull { matches(it.text, term) }
                if (first != null && first.start < 80) score += 4
            }
        }
        return score - (arabic.length + english.length) / 400
    }

    private fun matches(word: String, term: SearchQuery.Term): Boolean =
        if (term.prefix) word.startsWith(term.text) else word == term.text
}
