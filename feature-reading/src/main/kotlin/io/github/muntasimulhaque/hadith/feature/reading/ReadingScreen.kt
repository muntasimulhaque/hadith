package io.github.muntasimulhaque.hadith.feature.reading

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import android.view.accessibility.AccessibilityManager
import io.github.muntasimulhaque.hadith.core.Hadith
import io.github.muntasimulhaque.hadith.core.ReadingItem
import io.github.muntasimulhaque.hadith.core.key
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.Space
import io.github.muntasimulhaque.hadith.ui.theme.readingEnglish

/**
 * The reading: the page, its running head, its pill, and the actions strip.
 *
 * The page is the subject. The running head and the pill are guests: they
 * step aside as the reader reads down and come back on a scroll up or at the
 * top. The progress line stays. A head is keyed by where it falls, because a
 * chapter id repeats across books and six chapters resume after a neighbor
 * (owner decision, 0.3). The measure follows the reader's text size
 * (owner decision, 0.4). The actions strip rises without a scrim, and the
 * reading never becomes a dialog (owner decision, 0.5).
 */
@Composable
fun ReadingScreen(
    items: List<ReadingItem>,
    collectionTitle: String,
    bookTitle: String?,
    progress: Float?,
    translation: Boolean,
    step: Int,
    saved: Set<String>,
    actions: Hadith?,
    listState: LazyListState,
    onContents: () -> Unit,
    onSearch: () -> Unit,
    onTextSettings: () -> Unit,
    onOpenActions: (ReadingItem.Entry) -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit,
    onDismissActions: () -> Unit,
    onScrolled: (Int, Int) -> Unit,
) {
    val palette = LocalPalette.current
    // A reader who uses an accessibility service keeps the three doors in
    // reach; the chrome still steps aside for everyone else (owner decision, 0.4).
    val accessibility = LocalContext.current.getSystemService(AccessibilityManager::class.java)?.isEnabled == true
    var hidden by remember { mutableStateOf(false) }
    var last by remember { mutableIntStateOf(0) }
    var firstIndex by remember { mutableIntStateOf(0) }
    var lastOffset by remember { mutableIntStateOf(0) }
    LaunchedEffect(listState) {
        snapshotFlow {
            Triple(
                listState.firstVisibleItemIndex,
                listState.firstVisibleItemScrollOffset,
                listState.isScrollInProgress,
            )
        }.collect { (index, offset, scrolling) ->
            val current = index * 4000 + offset
            val jump = kotlin.math.abs(current - last) > 2000
            when {
                // The head of a book is not a page to hide the chrome over.
                accessibility || index <= 1 -> hidden = false
                jump -> hidden = false
                current > last + 60 && scrolling -> hidden = true
                current < last - 8 -> hidden = false
            }
            last = current
            if (index != firstIndex || kotlin.math.abs(offset - lastOffset) >= 32) {
                firstIndex = index
                lastOffset = offset
                onScrolled(index, offset)
            }
        }
    }
    val density = LocalDensity.current
    val englishStyle = readingEnglish(step)
    val measure = with(density) {
        (englishStyle.fontSize.toDp() * 34f).coerceAtMost(Space.measure)
    }
    Box(Modifier.fillMaxSize().background(palette.background)) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            contentPadding = PaddingValues(
                top = Space.runningHead + Space.page,
                bottom = Space.pill + Space.pillLift + Space.page,
                start = Space.page,
                end = Space.page,
            ),
        ) {
            items(
                items = items,
                key = { item -> item.key },
                contentType = { item ->
                    when (item) {
                        is ReadingItem.BookHead -> "book"
                        is ReadingItem.Heading -> "heading"
                        is ReadingItem.Entry -> "entry"
                    }
                },
            ) { item ->
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                    Box(Modifier.widthIn(max = measure)) {
                        when (item) {
                            is ReadingItem.BookHead -> BookHead(item.book)
                            is ReadingItem.Heading -> ChapterHead(item.chapter)
                            is ReadingItem.Entry -> HadithRow(
                                entry = item,
                                translation = translation,
                                step = step,
                                saved = item.hadith.reference.toString() in saved,
                                onClick = { onOpenActions(item) },
                            )
                        }
                    }
                }
            }
        }
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(Space.topFade)
                .background(
                    Brush.verticalGradient(
                        listOf(palette.background, palette.background.copy(alpha = 0f))
                    )
                )
        )
        AnimatedVisibility(
            visible = !hidden || accessibility,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            ReadingRunningHead(collectionTitle, bookTitle)
        }
        if (actions != null) {
            AnimatedVisibility(
                visible = true,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                HadithActions(
                    hadith = actions,
                    saved = actions.reference.toString() in saved,
                    onCopy = onCopy,
                    onShare = onShare,
                    onSave = onSave,
                    onDismiss = onDismissActions,
                )
            }
        } else {
            AnimatedVisibility(
                visible = !hidden || accessibility,
                enter = fadeIn() + slideInVertically { it },
                exit = fadeOut() + slideOutVertically { it },
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                ReadingPill(
                    onContents = onContents,
                    onSearch = onSearch,
                    onTextSettings = onTextSettings,
                )
            }
        }
        if (progress != null) {
            ReadingProgress(progress, Modifier.align(Alignment.BottomCenter))
        }
    }
}
