package io.github.muntasimulhaque.hadith.feature.reading

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import io.github.muntasimulhaque.hadith.ui.glyph.Glyph
import io.github.muntasimulhaque.hadith.ui.kit.GlyphButton
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.Space
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * The reading's bar as one number: how much of it stands over the page.
 *
 * The bar is the page's head, not a curtain. It has its own band above the
 * reading, and the page begins at the band's bottom, so no line is ever behind
 * it. A forward drag spends the bar first and the page only after the bar is
 * away; a backward drag brings the bar back first, and the line the reader is
 * returning to arrives below it (owner decision, 0.8; 0.7).
 *
 * The values are a moment and never saved: a rotation, a return from the
 * background, or a page turn opens with the bar standing, because the reader
 * has just arrived at the page. The reader's place is saved; the chrome is not
 * (owner decision, 0.8).
 */
class ReadingBarState(private val now: () -> Long = { System.nanoTime() }) {

    private val shownState = mutableFloatStateOf(1f)

    /** The bar's own place: 1 fully standing, 0 with only the status band left. */
    var shown: Float
        get() = shownState.floatValue
        private set(value) {
            shownState.floatValue = value
        }

    /** [shown] as state, for the bar alone; the reading passes it and never reads it. */
    val shownFraction: State<Float> get() = shownState

    /** The row and its air, without the status bar the phone owns. */
    var ownHeightPx by mutableIntStateOf(0)

    private var job: Job? = null

    private val samples = mutableListOf<TimedDelta>()

    /**
     * Spends [delta] on the bar and returns what the bar took. A forward drag
     * is negative and hides; a backward drag is positive and shows.
     */
    fun consume(delta: Float): Float {
        if (ownHeightPx <= 0 || delta == 0f) return 0f
        val range = ownHeightPx.toFloat()
        val current = shown.coerceIn(0f, 1f) * range
        val next = (current + delta).coerceIn(0f, range)
        shown = next / range
        val at = now()
        samples += TimedDelta(delta, at)
        while (samples.isNotEmpty() && at - samples.first().at > ReadingBarRule.ReleaseWindowNanos) {
            samples.removeAt(0)
        }
        while (samples.size > ReadingBarRule.ReleaseSamples) samples.removeAt(0)
        return next - current
    }

    /** A reader's finger is on the page: whatever the bar was doing is over. */
    fun stop() {
        job?.cancel()
        samples.clear()
    }

    /** The bar stands at once, for an arrival, a page turn, or a return. */
    fun showNow() {
        job?.cancel()
        samples.clear()
        shown = 1f
    }

    /** The finger lifted with the bar between its two ends. */
    fun settle(scope: CoroutineScope, reducedMotion: Boolean) {
        val target = ReadingBarRule.settleTarget(shown)
        val velocity = releaseVelocity(now())
        samples.clear()
        if (target == shown) return
        job?.cancel()
        job = scope.launch { animateTo(target, reducedMotion, velocity) }
    }

    private suspend fun animateTo(
        target: Float,
        reducedMotion: Boolean,
        velocity: Float,
    ) {
        if (reducedMotion) {
            shown = target
            return
        }
        animate(
            initialValue = shown,
            targetValue = target,
            initialVelocity = velocity,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = ReadingBarRule.SettleStiffness,
            ),
        ) { value, _ -> shown = value }
    }

    /** The finger's speed at the release, in shares of the bar's travel per second. */
    internal fun releaseVelocity(at: Long): Float =
        ReadingBarRule.releaseVelocity(samples, at, ownHeightPx)
}

/**
 * The bar's arithmetic, apart from its state so the JVM suite can pin it.
 *
 * The 0.5 split is the browser's own: a bar past its middle finishes opening
 * and a bar short of it finishes closing. It is a fact of the glass and not of
 * a screen, so it lives here beside the state and is measured without one
 * (owner decision, 0.8; 0.7).
 */
internal object ReadingBarRule {

    /** The fraction at which a released bar finishes opening rather than closing. */
    const val SnapFraction = 0.5f

    /** About 200 ms from rest, with no bounce past either end. */
    const val SettleStiffness = 400f

    /** How far back a release reads the finger's own speed. */
    const val ReleaseWindowNanos = 100_000_000L

    /** The most deltas a release reads, so a long drag cannot grow the trail. */
    const val ReleaseSamples = 8

    private const val OneMilliNanos = 1_000_000L
    private const val NanosPerSecond = 1_000_000_000f

    /** Which end a released bar finishes at. */
    fun settleTarget(shown: Float): Float =
        if (shown.coerceIn(0f, 1f) >= SnapFraction) 1f else 0f

    /**
     * The finger's speed at release, in shares of the bar's travel per second:
     * the deltas inside the window, over the time they cover, over the span the
     * bar moves. The settle takes it as its initial velocity (owner decision, 0.8).
     */
    fun releaseVelocity(samples: List<TimedDelta>, now: Long, spanPx: Int): Float {
        if (spanPx <= 0) return 0f
        val recent = samples.filter { now - it.at in 0..ReleaseWindowNanos }
        val first = recent.firstOrNull() ?: return 0f
        val elapsed = (now - first.at).coerceAtLeast(OneMilliNanos)
        val px = recent.sumOf { it.delta.toDouble() }.toFloat()
        return px / elapsed * NanosPerSecond / spanPx
    }
}

/** One finger delta on the bar, and when it arrived, for the release's speed. */
internal data class TimedDelta(val delta: Float, val at: Long)

/**
 * The page's one bar: previous at the left, the five acts in the middle, next
 * at the right.
 *
 * The page turn is the reading's frequent move, and the swipe is its frequent
 * gesture; the arrows are the single-pointer alternative, and the page's own
 * custom actions are the accessibility alternative. The acts wear ink; the
 * teal is the page's, not a button's (owner decision, 0.8; 0.7).
 *
 * The bar is a band, not an overlay. Its visible height is the status band plus
 * the standing share of the row, and the content is placed above the band by
 * the part that is away. When it is fully away, its semantics are cleared, so
 * TalkBack does not focus a control the reader cannot see. The page's custom
 * actions remain (owner decision, 0.8).
 */
@Composable
fun ReadingBar(
    shown: State<Float>,
    saved: Boolean,
    canPrevious: Boolean,
    canNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onContents: () -> Unit,
    onSearch: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onSettings: () -> Unit,
    onOwnHeight: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    val chrome = WindowInsets.statusBars.union(WindowInsets.displayCutout)
    val status = chrome.asPaddingValues().calculateTopPadding()
    val statusPx = with(LocalDensity.current) { status.roundToPx() }
    val away by remember(shown) { derivedStateOf { shown.value <= 0.001f } }
    Layout(
        content = {
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(palette.background)
                    .windowInsetsPadding(chrome)
                    .then(if (away) Modifier.clearAndSetSemantics {} else Modifier)
                    .onSizeChanged { onOwnHeight((it.height - statusPx).coerceAtLeast(0)) },
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    Modifier
                        .widthIn(max = Space.measure)
                        .fillMaxWidth()
                        .heightIn(min = Space.toolbar)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    GlyphButton(
                        Glyph.ChevronLeft,
                        stringResource(R.string.reading_previous),
                        onPrevious,
                        enabled = canPrevious,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GlyphButton(Glyph.Contents, stringResource(R.string.reading_contents), onContents)
                        GlyphButton(Glyph.Search, stringResource(R.string.reading_search), onSearch)
                        GlyphButton(
                            Glyph.Bookmark,
                            stringResource(R.string.action_save),
                            onSave,
                            filled = saved,
                            state = stringResource(if (saved) R.string.action_saved else R.string.action_not_saved),
                        )
                        GlyphButton(Glyph.Share, stringResource(R.string.action_share), onShare)
                        GlyphButton(Glyph.Settings, stringResource(R.string.reading_text_settings), onSettings)
                    }
                    GlyphButton(
                        Glyph.ChevronRight,
                        stringResource(R.string.reading_next),
                        onNext,
                        enabled = canNext,
                    )
                }
            }
            // The phone's status band is not the reader's to scroll away. The
            // moving row passes under it; this fixed paper band is drawn over
            // the row, so a half glyph never shows beside the status icons at
            // the moment the bar is fully away (owner decision, 0.8).
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(status)
                    .background(palette.background)
            )
        },
        modifier = modifier.fillMaxWidth().clipToBounds(),
    ) { measurables, constraints ->
        val reveal = shown.value.coerceIn(0f, 1f)
        val content = measurables.first().measure(constraints.copy(minHeight = 0))
        val statusBand = measurables[1].measure(
            constraints.copy(minHeight = 0, maxHeight = statusPx)
        )
        val own = (content.height - statusPx).coerceAtLeast(0)
        val visible = statusPx + (own * reveal).roundToInt()
        layout(constraints.maxWidth, visible) {
            content.place(x = 0, y = -(own * (1f - reveal)).roundToInt())
            statusBand.place(x = 0, y = 0)
        }
    }
}
