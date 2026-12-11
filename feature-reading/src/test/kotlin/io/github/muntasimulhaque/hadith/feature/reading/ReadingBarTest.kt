package io.github.muntasimulhaque.hadith.feature.reading

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The bar's arithmetic, pinned without a screen.
 *
 * The rule is the browser's, taken from the Quran app: the first part of a
 * scroll is the bar's, the rest is the page's; a backward scroll brings the
 * bar back before the page moves; a released bar finishes the nearer end. The
 * reading's text is never behind the bar, which is why the page waits for it
 * (owner decision, 1.1; 0.8; 0.7).
 */
class ReadingBarTest {

    private fun bar(height: Int = 48): ReadingBarState =
        ReadingBarState().apply { ownHeightPx = height }

    @Test
    fun `a forward drag spends itself on the bar before the page moves`() {
        val bar = bar()
        val consumed = bar.consume(-20f)
        assertEquals("the bar takes the whole drag while it has room", -20f, consumed, 0.001f)
        assertEquals("the bar is 28 of 48 shown", 28f / 48f, bar.shown, 0.001f)
    }

    @Test
    fun `a forward drag past the bar gives the rest to the page`() {
        val bar = bar()
        val consumed = bar.consume(-80f)
        assertEquals("the bar takes only its own height", -48f, consumed, 0.001f)
        assertEquals("the bar is away", 0f, bar.shown, 0.001f)
    }

    @Test
    fun `a backward drag shows the bar before the page moves`() {
        val bar = bar().apply { consume(-48f) }
        val consumed = bar.consume(20f)
        assertEquals("the bar takes the whole backward drag", 20f, consumed, 0.001f)
        assertEquals("the bar is 20 of 48 back", 20f / 48f, bar.shown, 0.001f)
    }

    @Test
    fun `the bar cannot overrun either end`() {
        val bar = bar()
        assertEquals("the bar takes no more than its own height", -48f, bar.consume(-999f), 0.001f)
        assertEquals(0f, bar.shown, 0.001f)
        assertEquals("a backward drag at the top shows only the bar", 48f, bar.consume(999f), 0.001f)
        assertEquals(1f, bar.shown, 0.001f)
        assertEquals("a standing bar has no room for a backward drag", 0f, bar.consume(40f), 0.001f)
    }

    @Test
    fun `a released bar finishes the nearer end`() {
        assertEquals("half is the split", 1f, ReadingBarRule.settleTarget(0.5f), 0f)
        assertEquals("past the middle opens", 1f, ReadingBarRule.settleTarget(0.51f), 0f)
        assertEquals("short of the middle closes", 0f, ReadingBarRule.settleTarget(0.49f), 0f)
        assertEquals("a standing bar stays standing", 1f, ReadingBarRule.settleTarget(1f), 0f)
        assertEquals("an away bar stays away", 0f, ReadingBarRule.settleTarget(0f), 0f)
    }

    @Test
    fun `a bar with no measured height takes nothing`() {
        val bar = ReadingBarState()
        assertEquals("the page keeps its whole drag", 0f, bar.consume(-40f), 0.001f)
        assertEquals("the bar stays standing", 1f, bar.shown, 0.001f)
    }

    @Test
    fun `a release carries the finger's own speed`() {
        val at = 1_000_000_000L
        val samples = listOf(
            TimedDelta(-20f, at),
            TimedDelta(-20f, at + 16_000_000L),
            TimedDelta(-20f, at + 32_000_000L),
        )
        assertEquals(
            "the finger's own speed",
            -60f / 40f * 1000f / 48f,
            ReadingBarRule.releaseVelocity(samples, at + 40_000_000L, 48),
            0.001f,
        )
    }

    @Test
    fun `a stale release has no speed`() {
        val at = 1_000_000_000L
        val samples = listOf(TimedDelta(-20f, at))
        assertEquals(0f, ReadingBarRule.releaseVelocity(samples, at + 200_000_000L, 48), 0f)
    }

    @Test
    fun `a bar with no height has no speed`() {
        val at = 1_000_000_000L
        val samples = listOf(TimedDelta(-20f, at))
        assertEquals(0f, ReadingBarRule.releaseVelocity(samples, at + 8_000_000L, 0), 0f)
    }

    @Test
    fun `stop clears the finger's trail`() {
        var clock = 1_000_000_000L
        val bar = ReadingBarState(now = { clock }).apply {
            ownHeightPx = 48
            consume(-20f)
        }
        clock += 8_000_000L
        assertTrue("the release before the stop: " + bar.releaseVelocity(clock), bar.releaseVelocity(clock) < 0f)
        bar.stop()
        assertEquals("a new gesture starts with no speed", 0f, bar.releaseVelocity(clock), 0f)
    }
}
