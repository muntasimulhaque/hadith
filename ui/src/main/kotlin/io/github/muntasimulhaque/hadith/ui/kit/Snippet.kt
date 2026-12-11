package io.github.muntasimulhaque.hadith.ui.kit

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.muntasimulhaque.hadith.core.snippetWindow
import io.github.muntasimulhaque.hadith.ui.theme.Space

/**
 * A line of text with the words a search found, washed in the rubric's found
 * tone: the letters keep their own ink, the found word keeps its firmer
 * weight, and the wash is the only mark, so the word stands in the text rather
 * than beside it (owner decision, 0.1).
 *
 * The wash is a rounded box per line, not a span's background, because a span
 * paints a rectangle and a rectangle is what a highlighter avoids. The boxes
 * are measured from the laid out text in the draw phase, so a match that wraps
 * gets one box on each line and an Arabic match keeps its right to left
 * edges. The text, the line breaks, and the layout never move; TalkBack reads
 * the text and not the wash (owner decision, 0.9).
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
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    Text(
        annotated(window.text, window.ranges),
        style = style.copy(textDirection = textDirection),
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { layout = it },
        modifier = modifier.drawBehind {
            val result = layout ?: return@drawBehind
            drawWashes(result, window.ranges, wash)
        },
    )
}

/**
 * The found word's firmer weight, without a background: the wash is drawn
 * behind the text by [Snippet], one rounded box per line.
 */
fun annotated(text: String, ranges: List<IntRange>): AnnotatedString = buildAnnotatedString {
    append(text)
    for (range in ranges) {
        val start = range.first.coerceIn(0, text.length)
        val end = (range.last + 1).coerceIn(start, text.length)
        if (end > start) addStyle(SpanStyle(fontWeight = FontWeight.Medium), start, end)
    }
}

/** The air around a found word, so the wash is a highlighter and not a box. */
private val WashAir = 2.dp

private fun DrawScope.drawWashes(
    layout: TextLayoutResult,
    ranges: List<IntRange>,
    wash: Color,
) {
    val textLength = layout.layoutInput.text.length
    val air = WashAir.toPx()
    val corner = CornerRadius(Space.washCorner.toPx())
    for (range in ranges) {
        val start = range.first.coerceIn(0, textLength)
        val end = (range.last + 1).coerceIn(start, textLength)
        if (end <= start) continue
        val firstLine = layout.getLineForOffset(start)
        val lastLine = layout.getLineForOffset(end - 1)
        for (line in firstLine..lastLine) {
            val lineStart = maxOf(start, layout.getLineStart(line))
            val lineEnd = minOf(end, layout.getLineEnd(line, visibleEnd = true))
            if (lineEnd <= lineStart) continue
            val first = layout.getBoundingBox(lineStart)
            val last = layout.getBoundingBox(lineEnd - 1)
            val left = (minOf(first.left, last.left) - air).coerceAtLeast(0f)
            val right = (maxOf(first.right, last.right) + air).coerceAtMost(size.width)
            val top = layout.getLineTop(line)
            val bottom = layout.getLineBottom(line)
            if (right <= left || bottom <= top) continue
            drawRoundRect(
                color = wash,
                topLeft = Offset(left, top),
                size = Size(right - left, bottom - top),
                cornerRadius = corner,
            )
        }
    }
}
