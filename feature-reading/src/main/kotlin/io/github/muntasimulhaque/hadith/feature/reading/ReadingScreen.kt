package io.github.muntasimulhaque.hadith.feature.reading

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette

/**
 * The reading: one hadith per page, left to right, with the book's own order.
 *
 * The toolbar and the turn are fixed; the page scrolls between them when the
 * hadith outruns the screen. The page's own running head says where the reader
 * is, so the toolbar holds only acts and no title. Nothing floats over the
 * text, and no rule separates the page from its furniture. The page is the
 * unit, not the viewport: a long narration scrolls instead of being cut (owner
 * decision, 0.7; 0.6).
 *
 * A page can be missing while it is read from the database; it is drawn as
 * paper, never as a spinner. The reader's position is the settled page, not
 * the first pixel of a window (owner decision, 0.6; 0.4 retired the window).
 *
 * The screen stays on while the reading is on the glass, if the reader chose
 * it; the modifier is released when the app leaves the foreground, so it never
 * keeps a background app alive (owner decision, 0.7).
 */
@Composable
fun ReadingScreen(
    pages: Map<Int, ReadingPage>,
    collectionTitle: String,
    pageCount: Int,
    initialPage: Int,
    jumpToken: Int,
    initialOffset: Int,
    offsetSort: Int?,
    translation: Boolean,
    step: Int,
    saved: Set<String>,
    keepScreenOn: Boolean,
    onNeedPage: (Int) -> Unit,
    onSettled: (Int) -> Unit,
    onOffset: (io.github.muntasimulhaque.hadith.core.Reference, Int) -> Unit,
    onContents: () -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
) {
    if (pageCount <= 0) return
    val palette = LocalPalette.current
    val start = initialPage.coerceIn(0, pageCount - 1)
    val pagerState = rememberPagerState(initialPage = start, pageCount = { pageCount })
    val scope = rememberCoroutineScope()

    LaunchedEffect(jumpToken) {
        val target = initialPage.coerceIn(0, pageCount - 1)
        if (pagerState.currentPage != target) pagerState.scrollToPage(target)
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.distinctUntilChanged().collect { onSettled(it) }
    }
    LaunchedEffect(pagerState.currentPage) {
        val page = pagerState.currentPage
        onNeedPage(page - 1)
        onNeedPage(page)
        onNeedPage(page + 1)
    }

    val currentPage = pagerState.currentPage
    val page = pages[currentPage]
    val savedNow = page?.hadith?.reference?.toString()?.let { it in saved } == true

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .then(if (keepScreenOn) Modifier.keepScreenOn() else Modifier)
    ) {
        ReadingToolbar(
            saved = savedNow,
            onContents = onContents,
            onSearch = onSearch,
            onSave = onSave,
            onShare = onShare,
            onSettings = onSettings,
        )
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            beyondViewportPageCount = 1,
            key = { index -> index },
        ) { index ->
            val item = pages[index]
            if (item == null) {
                LaunchedEffect(index) { onNeedPage(index) }
                Box(Modifier.fillMaxSize().background(palette.background))
            } else {
                key(item.hadith.sort, jumpToken) {
                    ReadingPageView(
                        page = item,
                        collectionTitle = collectionTitle,
                        translation = translation,
                        step = step,
                        initialOffset = if (item.hadith.sort == offsetSort) initialOffset else 0,
                        onOffset = { offset ->
                            if (index == pagerState.currentPage) onOffset(item.hadith.reference, offset)
                        },
                        onPrevious = if (index > 0) ({
                            scope.launch { pagerState.animateScrollToPage(index - 1) }
                        }) else null,
                        onNext = if (index < pageCount - 1) ({
                            scope.launch { pagerState.animateScrollToPage(index + 1) }
                        }) else null,
                    )
                }
            }
        }
        ReadingTurn(
            canPrevious = currentPage > 0,
            canNext = currentPage < pageCount - 1,
            onPrevious = {
                if (currentPage > 0) scope.launch { pagerState.animateScrollToPage(currentPage - 1) }
            },
            onNext = {
                if (currentPage < pageCount - 1) scope.launch { pagerState.animateScrollToPage(currentPage + 1) }
            },
        )
    }
}
