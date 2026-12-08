package io.github.muntasimulhaque.hadith.ui.glyph

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * The app's glyphs, drawn on a 24 unit grid with one stroke, so they belong to
 * the page rather than to a stock set. Ink by default; a saved mark may be
 * filled in the rubric (owner decision, 0.1).
 */
enum class Glyph { Search, Settings, Close, ChevronLeft, Copy, Share, Bookmark, Books }

@Composable
fun GlyphIcon(
    glyph: Glyph,
    tint: Color,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    size: Int = 24,
) {
    Canvas(modifier.size(size.dp)) {
        val unit = this.size.minDimension / 24f
        fun p(x: Float, y: Float) = Offset(x * unit, y * unit)
        val stroke = Stroke(width = 1.75f * unit, cap = StrokeCap.Round)
        when (glyph) {
            Glyph.Search -> {
                drawCircle(tint, radius = 6.4f * unit, center = p(10.5f, 10.5f), style = stroke)
                drawLine(tint, p(15.4f, 15.4f), p(20f, 20f), strokeWidth = 1.75f * unit, cap = StrokeCap.Round)
            }
            Glyph.Settings -> {
                for ((y, knob) in listOf(7f to 9f, 12f to 15f, 17f to 7f)) {
                    drawLine(tint, p(4f, y), p(20f, y), strokeWidth = 1.75f * unit, cap = StrokeCap.Round)
                    drawCircle(tint, radius = 2.1f * unit, center = p(knob, y), style = Stroke(width = 1.75f * unit))
                }
            }
            Glyph.Close -> {
                drawLine(tint, p(6f, 6f), p(18f, 18f), strokeWidth = 1.75f * unit, cap = StrokeCap.Round)
                drawLine(tint, p(18f, 6f), p(6f, 18f), strokeWidth = 1.75f * unit, cap = StrokeCap.Round)
            }
            Glyph.ChevronLeft -> {
                drawLine(tint, p(14f, 5f), p(7f, 12f), strokeWidth = 1.75f * unit, cap = StrokeCap.Round)
                drawLine(tint, p(7f, 12f), p(14f, 19f), strokeWidth = 1.75f * unit, cap = StrokeCap.Round)
            }
            Glyph.Copy -> {
                drawRoundRect(
                    tint,
                    topLeft = p(9f, 9f),
                    size = Size(11f * unit, 11f * unit),
                    cornerRadius = CornerRadius(2.5f * unit),
                    style = stroke,
                )
                val back = Path().apply {
                    moveTo(6f * unit, 15f * unit)
                    lineTo(6f * unit, 5.5f * unit)
                    quadraticTo(6f * unit, 4f * unit, 7.5f * unit, 4f * unit)
                    lineTo(15f * unit, 4f * unit)
                }
                drawPath(back, tint, style = stroke)
            }
            Glyph.Share -> {
                drawLine(tint, p(8.5f, 12f), p(16f, 7.5f), strokeWidth = 1.75f * unit, cap = StrokeCap.Round)
                drawLine(tint, p(8.5f, 12f), p(16f, 16.5f), strokeWidth = 1.75f * unit, cap = StrokeCap.Round)
                drawCircle(tint, radius = 2.2f * unit, center = p(6.5f, 12f), style = Stroke(width = 1.75f * unit))
                drawCircle(tint, radius = 2.2f * unit, center = p(17.5f, 6.5f), style = Stroke(width = 1.75f * unit))
                drawCircle(tint, radius = 2.2f * unit, center = p(17.5f, 17.5f), style = Stroke(width = 1.75f * unit))
            }
            Glyph.Bookmark -> {
                val path = bookmarkPath(unit)
                if (filled) drawPath(path, tint) else drawPath(path, tint, style = stroke)
            }
            Glyph.Books -> {
                drawRoundRect(
                    tint,
                    topLeft = p(4f, 4f),
                    size = Size(7f * unit, 16f * unit),
                    cornerRadius = CornerRadius(1.5f * unit),
                    style = stroke,
                )
                drawRoundRect(
                    tint,
                    topLeft = p(13f, 4f),
                    size = Size(7f * unit, 16f * unit),
                    cornerRadius = CornerRadius(1.5f * unit),
                    style = stroke,
                )
                drawLine(tint, p(5.6f, 7f), p(9.4f, 7f), strokeWidth = 1.5f * unit, cap = StrokeCap.Round)
                drawLine(tint, p(14.6f, 7f), p(18.4f, 7f), strokeWidth = 1.5f * unit, cap = StrokeCap.Round)
            }
        }
    }
}

private fun bookmarkPath(unit: Float): Path = Path().apply {
    moveTo(6.5f * unit, 4f * unit)
    lineTo(17.5f * unit, 4f * unit)
    lineTo(17.5f * unit, 20f * unit)
    lineTo(12f * unit, 15.6f * unit)
    lineTo(6.5f * unit, 20f * unit)
    close()
}
