package io.github.muntasimulhaque.hadith.ui.kit

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import io.github.muntasimulhaque.hadith.ui.theme.Kitab

/**
 * The Prophet's mark (U+FDFA) in an English line.
 *
 * Literata has no glyph for it, and a tofu box in the middle of a hadith is
 * not a translation's typography. The mark is drawn in the Arabic face, one
 * character, so the sentence keeps its words and the mark keeps its shape
 * (owner decision, 0.1).
 */
fun withProphetsMark(text: String): AnnotatedString = buildAnnotatedString {
    var start = 0
    for (index in text.indices) {
        if (text[index] == '\uFDFA') {
            append(text.substring(start, index))
            pushStyle(SpanStyle(fontFamily = Kitab))
            append(text[index])
            pop()
            start = index + 1
        }
    }
    append(text.substring(start))
}
