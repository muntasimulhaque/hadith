package io.github.muntasimulhaque.hadith.feature.reading

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.muntasimulhaque.hadith.core.ReadingItem
import io.github.muntasimulhaque.hadith.core.key
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.Space

/**
 * The reading: the bar, and the page under it.
 *
 * The bar steps aside as the reader reads down the page and comes back on any
 * scroll up or at the top, so the text keeps the screen; there is no home
 * screen and no permanent chrome (owner decision, 0.1). A head is keyed by
 * where it falls, because a chapter id repeats across books and six chapters
 * resume after a neighbor (owner decision, 0.3).
 */
@Composable
fun ReadingScreen(
    items: List<ReadingItem>,
    title: String,
    subtitle: String,
    cue: String?,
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
    val firstIndex by remember { derivedStateOf { listState.firstVisibleItemIndex } }
    val firstOffset by remember { derivedStateOf { listState.firstVisibleItemScrollOffset } }
    var hidden by remember { mutableStateOf(false) }
    var last by remember { mutableIntStateOf(0) }
    LaunchedEffect(firstIndex, firstOffset) {
        val current = firstIndex * 4000 + firstOffset
        val jump = kotlin.math.abs(current - last) > 2000
        when {
            // The head of a book is not a page to hide the bar over.
            firstIndex <= 1 -> hidden = false
            jump -> hidden = false
            current > last + 60 -> hidden = true
            current < last - 8 -> hidden = false
        }
        last = current
        onScrolled(firstIndex)
    }
    Box(Modifier.fillMaxSize().background(palette.background)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = Space.bar + Space.page,
                bottom = 64.dp,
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
                    Box(Modifier.widthIn(max = Space.measure)) {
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
            visible = !hidden,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            ReadingBar(
                title = title,
                subtitle = subtitle,
                cue = cue,
                searchDescription = searchDescription,
                settingsDescription = settingsDescription,
                browseDescription = browseDescription,
                onBrowse = onBrowse,
                onSearch = onSearch,
                onSettings = onSettings,
                modifier = Modifier.fillMaxWidth().statusBarsPadding(),
            )
        }
    }
}
