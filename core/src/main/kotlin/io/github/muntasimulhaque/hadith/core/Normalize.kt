package io.github.muntasimulhaque.hadith.core

import java.text.Normalizer

/**
 * The one normalizer, called by the content build and by the app.
 *
 * The search index stores this function's output and every query runs through
 * it, so a change here changes both sides at once. The app never indexes:
 * `tools` builds the index on the desktop, because forty megabytes of index
 * would cost the phone seconds on its first run, and the speed gates of the
 * plan ask for one (owner decision, 0.1).
 */
object Normalize {

    private val marks = buildSet {
        for (c in 0x064B..0x0655) add(c)          // the vowel marks and the sukun
        add(0x0670)                                // superscript alef
        for (c in 0x06D6..0x06ED) add(c)           // the Quranic annotation signs
        add(0x0640)                                // tatweel
    }

    /** The Arabic text as the index and the query see it. */
    fun arabic(text: String): String {
        val folded = StringBuilder(text.length)
        for (ch in Normalizer.normalize(text, Normalizer.Form.NFKC)) {
            val c = ch.code
            if (c in marks) continue
            folded.append(
                when (ch) {
                    '\u0623', '\u0625', '\u0622', '\u0671' -> '\u0627' // alef forms
                    '\u0649' -> '\u064A'                                     // alef maqsura
                    '\u0629' -> '\u0647'                                     // ta marbuta
                    else -> ch
                }
            )
        }
        return collapse(folded)
    }

    /** The English text as the index and the query see it. */
    fun english(text: String): String =
        collapse(StringBuilder(Normalizer.normalize(text, Normalizer.Form.NFKC).lowercase()))

    /** True when [token] holds a character of the Arabic block. */
    fun isArabic(token: String): Boolean = token.any { it.code in 0x0600..0x06FF }

    /**
     * The forms one Arabic word is searched as: as written, and with or without
     * the article alif-lam, because salat and as-salat are one word to a reader
     * and the text uses both. Allah is never split: stripping its article would
     * make it the word for "for Him" (owner decision, 0.3).
     */
    fun forms(word: String): List<String> {
        // The article is an Arabic rule. Applying it to an English word made
        // "although" answer "though" in ranking and highlighting (0.4).
        if (!isArabic(word)) return listOf(word)
        if (word == "الله") return listOf(word)
        return if (word.startsWith("ال")) {
            val bare = word.substring(2)
            if (bare.length >= 3) listOf(word, bare) else listOf(word)
        } else {
            if (word.length >= 3) listOf(word, "ال" + word) else listOf(word)
        }
    }

    /** True when [word] in the text answers [term]: the same word, the article aside. */
    fun same(word: String, term: String, prefix: Boolean): Boolean =
        forms(term).any { form -> if (prefix) word.startsWith(form) else word == form }

    /**
     * The words of [text], each normalized by the rule of its own script,
     * with the run boundaries kept so a match can be drawn where it fell.
     */
    fun words(text: String): List<Word> {
        val words = ArrayList<Word>()
        var start = -1
        for (i in text.indices) {
            // A combining mark is part of the word it sits on: a fatha is not a
            // separator, and a splitter that thought it was cut every Arabic
            // word into letters (owner decision, 0.1).
            val type = Character.getType(text[i])
            val letter = Character.isLetterOrDigit(text[i]) ||
                type == Character.NON_SPACING_MARK.toInt() ||
                type == Character.COMBINING_SPACING_MARK.toInt() ||
                type == Character.ENCLOSING_MARK.toInt()
            if (letter && start < 0) start = i
            if ((!letter || i == text.lastIndex) && start >= 0) {
                val end = if (letter) i + 1 else i
                val raw = text.substring(start, end)
                if (raw.isNotEmpty()) {
                    words.add(Word(start, end, if (isArabic(raw)) arabic(raw) else english(raw)))
                }
                start = -1
            }
        }
        return words
    }

    /** One run of letters or digits and the normalized text it stands for. */
    data class Word(val start: Int, val end: Int, val text: String)

    private fun collapse(text: StringBuilder): String {
        val out = StringBuilder(text.length)
        var space = false
        for (ch in text) {
            if (ch.isWhitespace()) {
                space = out.isNotEmpty()
                continue
            }
            if (space) {
                out.append(' ')
                space = false
            }
            out.append(ch)
        }
        return out.toString()
    }
}
