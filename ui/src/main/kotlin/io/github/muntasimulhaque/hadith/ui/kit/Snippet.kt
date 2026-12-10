package io.github.muntasimulhaque.hadith.ui.kit

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import io.github.muntasimulhaque.hadith.core.snippetWindow

/**
 * A line of text with the words a search found washed in the rubric's found
 * tone: the letters keep their own ink, and the wash is the only mark, so the
 * found word stands in the text rather than beside it (owner decision, 0.1).
 * The window begins near the first found word, so a long hadith's opening
 * never uses the snippet's few lines out of the found word's sight (owner
 * decision, 0.5).
 */
@Composable
fun Snippet(
    text: String,
    ranges: List<IntRange>,
    style: TextStyle,
    color: Color,
    wash: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = 3,
    textDirection: TextDirection = TextDirection.Unspecified,
) {
    val window = remember(text, ranges) { snippetWindow(text, ranges) }
    Text(
        annotated(window.text, window.ranges, wash),
        style = style.copy(textDirection = textDirection),
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

fun annotated(text: String, ranges: List<IntRange>, wash: Color): AnnotatedString = buildAnnotatedString {
    append(text)
    for (range in ranges) {
        val start = range.first.coerceIn(0, text.length)
        val end = (range.last + 1).coerceIn(start, text.length)
        if (end > start) addStyle(SpanStyle(background = wash, fontWeight = FontWeight.Medium), start, end)
    }
}
