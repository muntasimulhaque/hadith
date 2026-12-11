package io.github.muntasimulhaque.hadith.feature.reading

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import io.github.muntasimulhaque.hadith.ui.kit.rememberReducedMotion
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette

/**
 * The reading: one hadith per page, left to right, with the book's own order.
 *
 * The bar follows the turn: it hides as the reader moves forward and returns
 * as they move back, the way a browser's own bar does, and a backward drag
 * brings it back by hand. A forward drag is the page's own, so the reading
 * never pays the bar's travel before it moves (owner decision, 1.0; 0.9; 0.8;
 * 0.7; 0.6). The page's running head says where the reader is, so the bar
 * holds the turn and the acts, and no title. Nothing floats over the text, and
 * no rule separates the page from its furniture. The page is the unit, not the
 * viewport: a long narration scrolls instead of being cut.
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
    val bar = remember { ReadingBarState() }
    val reducedMotion by rememberReducedMotion()
    var lastPage by remember { mutableIntStateOf(start) }
    // The bar's own arrows are the single-pointer reader's road forward, so a
    // turn they make keeps the bar standing; a swipe forward puts it away
    // (owner decision, 1.0).
    var viaBar by remember { mutableStateOf(false) }

    LaunchedEffect(jumpToken) {
        val target = initialPage.coerceIn(0, pageCount - 1)
        if (pagerState.currentPage != target) pagerState.scrollToPage(target)
        lastPage = target
        bar.showNow()
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.distinctUntilChanged().collect { page ->
            // The turn decides: a forward turn puts the bar away, a backward
            // turn and an arrival bring it back. A jump arrived by itself, and
            // the arrows were the reader's own hand on the bar (owner
            // decision, 1.0).
            val forward = !ReadingBarRule.showsAfterTurn(lastPage, page)
            if (forward && !viaBar) bar.hideNow() else bar.showNow()
            viaBar = false
            lastPage = page
            onSettled(page)
        }
    }
    LaunchedEffect(pagerState.currentPage) {
        val page = pagerState.currentPage
        onNeedPage(page - 1)
        onNeedPage(page)
        onNeedPage(page + 1)
    }

    // A reader who comes back to the page is at its head: the bar stands over
    // the place they left, and the place is still the page's own memory.
    val lifecycle = LocalLifecycleOwner.current
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) bar.showNow()
        }
        lifecycle.lifecycle.addObserver(observer)
        onDispose { lifecycle.lifecycle.removeObserver(observer) }
    }

    val currentPage = pagerState.currentPage
    val page = pages[currentPage]
    val savedNow = page?.hadith?.reference?.toString()?.let { it in saved } == true

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
            .then(if (keepScreenOn) Modifier.keepScreenOn() else Modifier)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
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
                        onBarScroll = { delta ->
                            if (index == pagerState.currentPage) {
                                bar.stop()
                                bar.reveal(delta)
                            } else {
                                0f
                            }
                        },
                        onBarSettled = {
                            if (index == pagerState.currentPage) bar.settle(scope, reducedMotion)
                        },
                    )
                }
            }
        }
        ReadingBar(
            shown = bar.shownFraction,
            saved = savedNow,
            canPrevious = currentPage > 0,
            canNext = currentPage < pageCount - 1,
            onPrevious = {
                if (currentPage > 0) {
                    viaBar = true
                    scope.launch { pagerState.animateScrollToPage(currentPage - 1) }
                }
            },
            onNext = {
                if (currentPage < pageCount - 1) {
                    viaBar = true
                    scope.launch { pagerState.animateScrollToPage(currentPage + 1) }
                }
            },
            onContents = onContents,
            onSearch = onSearch,
            onSave = onSave,
            onShare = onShare,
            onSettings = onSettings,
            onOwnHeight = { bar.ownHeightPx = it },
        )
    }
}
