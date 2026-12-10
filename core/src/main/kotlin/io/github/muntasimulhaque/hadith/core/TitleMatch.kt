package io.github.muntasimulhaque.hadith.core

/**
 * The titles a query names, by the same prefix rule the reading's search uses:
 * every word of the query starts a word of the title. The titles are
 * normalized once when the library is read, because asking 2,577 chapters on
 * every keystroke is not a search, it is a rebuild (owner decision, 0.6).
 */
fun <T> titleMatches(titled: List<Pair<T, List<Normalize.Word>>>, query: String): List<T> {
    val words = Normalize.words(query)
    if (words.isEmpty()) return emptyList()
    return titled.filter { (_, title) ->
        words.all { term -> title.any { it.text.startsWith(term.text) } }
    }.map { it.first }
}
