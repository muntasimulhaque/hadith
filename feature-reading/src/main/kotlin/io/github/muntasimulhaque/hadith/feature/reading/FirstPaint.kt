package io.github.muntasimulhaque.hadith.feature.reading

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.uiLabel

/**
 * The first paint: the page's ground, the app's Arabic word, its name, and one
 * line that says the text is being prepared. It is shown only while the
 * database is copied, once per install and once per content update.
 */
@Composable
fun FirstPaint(
    title: String,
    subtitle: String,
    preparing: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    Box(modifier.fillMaxSize().background(palette.background), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(32.dp),
        ) {
            Text(title, fontSize = 56.sp, color = palette.ink, lineHeight = 64.sp)
            Text(
                subtitle,
                fontStyle = FontStyle.Italic,
                fontSize = 20.sp,
                color = palette.ink.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                preparing,
                style = uiLabel(),
                color = palette.muted,
                modifier = Modifier.padding(top = 32.dp),
            )
            val transition = rememberInfiniteTransition(label = "preparing")
            val travel by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
                label = "travel",
            )
            Canvas(
                Modifier
                    .size(width = 120.dp, height = 2.dp)
                    .padding(top = 12.dp)
                    .semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate },
            ) {
                val y = size.height / 2
                drawLine(palette.outline, Offset(0f, y), Offset(size.width, y), strokeWidth = size.height)
                val start = travel * size.width
                drawLine(
                    palette.rubric,
                    Offset(start, y),
                    Offset((start + size.width / 4).coerceAtMost(size.width), y),
                    strokeWidth = size.height,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}
