package io.github.muntasimulhaque.hadith.core

/**
 * What the reader typed, read as one of four things.
 *
 * A bare number is a jump to that number in both books; a name and a number
 * (muslim 8) is a jump to that book; anything else is words, where the last
 * word is a prefix so a search answers while the reader types, and a quoted
 * span is one phrase (owner decision, 0.1).
 */
sealed interface SearchQuery {
    data object Empty : SearchQuery
    data class NumberJump(val base: Int, val suffix: String) : SearchQuery
    data class ReferenceJump(val reference: Reference) : SearchQuery
    data class Text(val terms: List<Term>) : SearchQuery

    /** One word, or one quoted phrase, and whether it is a prefix. */
    data class Term(val text: String, val prefix: Boolean) {
        val phrase: Boolean get() = text.contains(' ')
    }

    companion object {
        private val jump = Regex("^(bukhari|bukari|muslim)\\s+(\\d+)([a-z]?)$", RegexOption.IGNORE_CASE)
        private val bare = Regex("^(\\d+)([a-z]?)$")

        fun parse(raw: String): SearchQuery {
            val text = raw.trim()
            if (text.isEmpty()) return Empty
            bare.matchEntire(text)?.let {
                val (digits, suffix) = it.destructured
                return NumberJump(digits.toIntOrNull() ?: return Empty, suffix)
            }
            jump.matchEntire(text)?.let {
                val (book, digits, suffix) = it.destructured
                val collection = if (book.lowercase().startsWith("muslim")) Collection.Muslim else Collection.Bukhari
                return ReferenceJump(Reference(collection, digits + suffix))
            }
            return words(text)
        }

        /**
         * The FTS expression for [terms]: an exact word is a quoted word, a
         * phrase stays quoted, a prefix wears its star, and one space between
         * them is FTS's AND.
         */
        fun matchOf(terms: List<Term>): String = terms.joinToString(" ") { term ->
            when {
                term.phrase -> "\"" + term.text.replace("\"", "\"\"") + "\""
                term.prefix -> term.text.replace("\"", "\"\"") + "*"
                else -> "\"" + term.text.replace("\"", "\"\"") + "\""
            }
        }

        /** The terms of [text] written in Arabic script. */
        fun arabicTerms(terms: List<Term>): List<Term> = terms.filter { Normalize.isArabic(it.text) }

        /** The terms of [text] written in the Latin script. */
        fun latinTerms(terms: List<Term>): List<Term> =
            terms.filter { !Normalize.isArabic(it.text) }

        private fun words(input: String): SearchQuery {
            val terms = ArrayList<Term>()
            var i = 0
            val loose = StringBuilder()
            while (i < input.length) {
                val ch = input[i]
                if (ch == '"') {
                    val close = input.indexOf('"', i + 1)
                    val span = if (close < 0) input.substring(i + 1) else input.substring(i + 1, close)
                    val phrase = Normalize.words(span).joinToString(" ") { it.text }
                    if (phrase.isNotEmpty()) terms.add(Term(phrase, prefix = false))
                    i = if (close < 0) input.length else close + 1
                    loose.append(' ')
                    continue
                }
                loose.append(ch)
                i++
            }
            val words = Normalize.words(loose.toString())
            for ((index, word) in words.withIndex()) {
                terms.add(Term(word.text, prefix = index == words.lastIndex))
            }
            if (terms.isEmpty()) return Empty
            return Text(terms)
        }
    }
}
