package io.github.muntasimulhaque.hadith.core

import kotlin.math.max
import kotlin.math.min

/**
 * A preview of a text around the words a search found.
 *
 * The reading keeps its paragraphs, but a snippet is one run of words: a
 * paragraph gap in three lines would spend two of them on nothing and push
 * the found word out of view (owner decision, 0.5). The window starts a few
 * words before the first match, the whitespace inside it collapses to single
 * spaces, and the found ranges move with the letters they name. A window that
 * starts in the middle of the text opens with an ellipsis, so an excerpt is
 * never mistaken for the beginning of the hadith (owner decision, 1.1).
 */
data class SnippetWindow(val text: String, val ranges: List<IntRange>)

/**
 * The words around the first found range, at most [lead] characters before
 * it, with its paragraph gaps closed. A text with no range is returned whole.
 */
fun snippetWindow(text: String, ranges: List<IntRange>, lead: Int = 48): SnippetWindow {
    val found = ranges.filter { it.first in text.indices && it.last >= it.first }
    if (found.isEmpty()) return SnippetWindow(collapse(text, 0, text.length).text, emptyList())
    val first = found.first().first
    var start = max(0, first - lead)
    if (start > 0) {
        // Begin at a word, never in the middle of one.
        val space = text.lastIndexOf(' ', start)
        val line = text.lastIndexOf('\n', start)
        val boundary = max(space, line)
        start = if (boundary > 0) boundary + 1 else start
    }
    val body = collapse(text, start, text.length)
    val prefix = if (start > 0) "… " else ""
    val shift = prefix.length
    val mapped = found.mapNotNull { range ->
        val from = body.map[range.first - start] + shift
        val to = body.map[min(range.last + 1, text.length) - start] + shift
        if (to > from) from until to else null
    }
    return SnippetWindow(prefix + body.text, mapped)
}

private class Collapsed(val text: String, val map: IntArray)

/** [from, to) with every run of whitespace as one space; map[old - from] is the new index. */
private fun collapse(text: String, from: Int, to: Int): Collapsed {
    val out = StringBuilder(to - from)
    val map = IntArray(to - from + 1)
    var space = false
    for (index in from until to) {
        val character = text[index]
        if (character.isWhitespace()) {
            space = true
            map[index - from] = out.length
            continue
        }
        if (space && out.isNotEmpty()) out.append(' ')
        space = false
        map[index - from] = out.length
        out.append(character)
    }
    map[to - from] = out.length
    return Collapsed(out.toString(), map)
}
