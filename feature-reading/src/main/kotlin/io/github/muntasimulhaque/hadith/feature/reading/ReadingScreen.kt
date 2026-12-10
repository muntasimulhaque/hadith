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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import android.view.accessibility.AccessibilityManager
import io.github.muntasimulhaque.hadith.core.ReadingItem
import io.github.muntasimulhaque.hadith.core.key
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.Space
import io.github.muntasimulhaque.hadith.ui.theme.readingEnglish

/**
 * The reading: the bar, and the page under it.
 *
 * The bar steps aside as the reader reads down the page and comes back on any
 * scroll up or at the top, so the text keeps the screen; there is no home
 * screen and no permanent chrome (owner decision, 0.1). A head is keyed by
 * where it falls, because a chapter id repeats across books and six chapters
 * resume after a neighbor (owner decision, 0.3). The measure follows the
 * reader's text size, and a thin progress line appears only while the bar is
 * away (owner decision, 0.4).
 */
@Composable
fun ReadingScreen(
    items: List<ReadingItem>,
    title: String,
    subtitle: String,
    cue: String?,
    cueDescription: String?,
    progress: Float?,
    translation: Boolean,
    step: Int,
    saved: Set<String>,
    cardLabel: String,
    searchDescription: String,
    settingsDescription: String,
    browseDescription: String,
    listState: LazyListState,
    onBrowse: () -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    onOpenCard: (ReadingItem.Entry) -> Unit,
    onScrolled: (Int) -> Unit,
) {
    val palette = LocalPalette.current
    // A reader who uses an accessibility service keeps the three doors in
    // reach; the bar still steps aside for everyone else (owner decision, 0.4).
    val accessibility = LocalContext.current.getSystemService(AccessibilityManager::class.java)?.isEnabled == true
    var hidden by remember { mutableStateOf(false) }
    var last by remember { mutableIntStateOf(0) }
    var firstIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collect { (index, offset) ->
                val current = index * 4000 + offset
                val jump = kotlin.math.abs(current - last) > 2000
                when {
                    // The head of a book is not a page to hide the bar over.
                    accessibility || index <= 1 -> hidden = false
                    jump -> hidden = false
                    current > last + 60 -> hidden = true
                    current < last - 8 -> hidden = false
                }
                last = current
                if (index != firstIndex) {
                    firstIndex = index
                    onScrolled(index)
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
                top = Space.bar + Space.page,
                bottom = 32.dp,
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
                            is ReadingItem.BookHead -> BookHead(item.book, step)
                            is ReadingItem.Heading -> ChapterHead(item.chapter, step)
                            is ReadingItem.Entry -> HadithRow(
                                entry = item,
                                translation = translation,
                                step = step,
                                saved = item.hadith.reference.toString() in saved,
                                onClick = { onOpenCard(item) },
                                cardLabel = cardLabel,
                            )
                        }
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = !hidden || accessibility,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            ReadingBar(
                title = title,
                subtitle = subtitle,
                cue = cue,
                cueDescription = cueDescription,
                searchDescription = searchDescription,
                settingsDescription = settingsDescription,
                browseDescription = browseDescription,
                onBrowse = onBrowse,
                onSearch = onSearch,
                onSettings = onSettings,
                measure = measure,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            )
        }
        if (!accessibility && hidden && progress != null) {
            ReadingProgress(progress, measure, Modifier.align(Alignment.BottomCenter))
        }
    }
}

@Composable
private fun ReadingProgress(progress: Float, measure: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    val fraction = progress.coerceIn(0f, 1f)
    Box(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 6.dp, start = Space.page, end = Space.page),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .widthIn(max = measure)
                .fillMaxWidth()
                .height(2.dp)
                .background(palette.outline)
                .semantics { progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f) },
        ) {
            Box(
                Modifier
                    .fillMaxWidth(fraction)
                    .height(2.dp)
                    .background(palette.rubric)
            )
        }
    }
}
