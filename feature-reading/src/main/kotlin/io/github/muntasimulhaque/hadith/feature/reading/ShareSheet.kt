package io.github.muntasimulhaque.hadith.feature.reading

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.muntasimulhaque.hadith.core.Book
import io.github.muntasimulhaque.hadith.core.Hadith
import io.github.muntasimulhaque.hadith.ui.kit.AppSheet
import io.github.muntasimulhaque.hadith.ui.kit.TextButton
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.Space
import io.github.muntasimulhaque.hadith.ui.theme.uiLabel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Every sentence the share sheet says, in one place. */
data class ShareStrings(
    val title: String,
    val image: String,
    val text: String,
    val preview: String,
    val failed: String,
    val close: String,
)

/**
 * The share sheet: the card as it will be sent, then two choices side by side,
 * Share text and Share image. The preview is the **whole card**, scaled to fit
 * the glass, so any hadith is shown entirely and nothing is cut; the longest
 * card becomes a thumbnail, which is the card and not a crop
 * (owner decision, 1.1; 1.0 showed the head and cut the rest). The preview
 * wears the card's own corner on the glass: the 16 dp radius belongs to the
 * view, not to the PNG, so a long card's thumbnail keeps the shape and the
 * shared file stays a page with square corners (owner decision, 1.2). It
 * never scrolls, and the sheet draws no dimensions and no title. Image sends
 * one file; text sends the whole hadith. The sheet prepares the card and its
 * preview on IO and never blocks the frame (owner decision, 0.9; 0.7).
 */
@Composable
fun ShareSheet(
    hadith: Hadith,
    book: Book?,
    strings: ShareStrings,
    onShareImage: (java.io.File) -> Unit,
    onShareText: () -> Unit,
    onFailed: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var card by remember { mutableStateOf<ShareCard.Card?>(null) }
    var preview by remember { mutableStateOf<CardPreview?>(null) }
    var preparing by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    LaunchedEffect(hadith.reference.toString(), book?.number) {
        failed = false
        preview = null
        card = null
        try {
            card = withContext(Dispatchers.IO) { ShareCard.prepare(context, hadith, book) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            failed = true
            onFailed()
        }
    }
    val shown = preview
    DisposableEffect(shown) {
        onDispose { shown?.bitmap?.recycle() }
    }

    AppSheet(
        title = null,
        paneTitle = strings.title,
        onDismiss = onDismiss,
        closeDescription = strings.close,
        full = true,
    ) {
        Column(Modifier.fillMaxSize()) {
            BoxWithConstraints(
                Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                // The preview is built for the box it will stand in: the
                // whole card, scaled to fit, so nothing is cut (owner
                // decision, 1.1).
                val density = LocalDensity.current
                val widthPx = with(density) { maxWidth.roundToPx() }
                val heightPx = with(density) { maxHeight.roundToPx() }
                LaunchedEffect(card, widthPx, heightPx) {
                    val ready = card ?: return@LaunchedEffect
                    if (widthPx <= 0 || heightPx <= 0) return@LaunchedEffect
                    try {
                        preview = withContext(Dispatchers.IO) { ready.preview(widthPx, heightPx) }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Throwable) {
                        failed = true
                        onFailed()
                    }
                }
                val bitmap = shown?.bitmap
                if (bitmap != null) {
                    Box(
                        Modifier
                            .aspectRatio(bitmap.width.toFloat() / bitmap.height)
                            .clip(RoundedCornerShape(Space.cardCorner)),
                    ) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = strings.preview,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.FillBounds,
                        )
                    }
                } else {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(320.dp)
                            .background(palette.background),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (failed) {
                            Text(
                                strings.failed,
                                style = uiLabel(),
                                color = palette.muted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(24.dp),
                            )
                        }
                    }
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    text = strings.text,
                    onClick = onShareText,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = strings.image,
                    onClick = {
                        val ready = card
                        if (ready != null && !preparing) {
                            preparing = true
                            scope.launch {
                                try {
                                    val file = withContext(Dispatchers.IO) { ready.render(context) }
                                    onShareImage(file)
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Throwable) {
                                    onFailed()
                                } finally {
                                    preparing = false
                                }
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    enabled = card != null && !preparing,
                    filled = true,
                )
            }
        }
    }
}
