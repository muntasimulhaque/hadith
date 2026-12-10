package io.github.muntasimulhaque.hadith.ui.kit

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.sp
import io.github.muntasimulhaque.hadith.ui.theme.ArabicLocale
import io.github.muntasimulhaque.hadith.ui.theme.Kitab
import io.github.muntasimulhaque.hadith.ui.theme.Steps

/**
 * The Prophet's mark (U+FDFA) in an English line.
 *
 * Literata has no glyph for it, and a tofu box in the middle of a hadith is
 * not a translation's typography. The mark is drawn in the Arabic face, a
 * little above the text's own size so it does not disappear between the
 * Latin words, and it carries the Arabic language for TalkBack (owner
 * decision, 0.1; 0.4).
 */
fun withProphetsMark(text: String, step: Int): AnnotatedString = buildAnnotatedString {
    var start = 0
    for (index in text.indices) {
        if (text[index] == '\uFDFA') {
            append(text.substring(start, index))
            pushStyle(
                SpanStyle(
                    fontFamily = Kitab,
                    fontSize = (Steps.englishSize(step) * 1.45f).sp,
                    localeList = ArabicLocale,
                )
            )
            append(text[index])
            pop()
            start = index + 1
        }
    }
    append(text.substring(start))
}
