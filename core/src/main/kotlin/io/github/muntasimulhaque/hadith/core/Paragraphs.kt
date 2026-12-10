package io.github.muntasimulhaque.hadith.core

/**
 * The paragraphs of a hadith's text.
 *
 * The database separates paragraphs with a blank line. A single newline is a
 * line break inside a paragraph, never a paragraph gap: the source's HTML
 * writes a br that way, and a source wrap is not a paragraph (owner decision, 0.5).
 */
fun paragraphs(text: String): List<String> =
    text.split("\n\n")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
