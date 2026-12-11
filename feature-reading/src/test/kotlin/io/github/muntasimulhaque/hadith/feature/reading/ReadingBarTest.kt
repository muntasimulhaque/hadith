package io.github.muntasimulhaque.hadith.feature.reading

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The bar's arithmetic, pinned without a screen.
 *
 * The turn decides: forward puts the bar away, backward brings it back. The
 * finger can bring it back too, and a released bar finishes the nearer end.
 * A forward drag is the page's own, so the reading never pays the bar's travel
 * before the text moves. The reading's text is never behind the bar, which is
 * why the page waits for it (owner decision, 1.0; 0.8).
 */
class ReadingBarTest {

    private fun bar(height: Int = 48): ReadingBarState =
        ReadingBarState().apply { ownHeightPx = height }

    @Test
    fun `a forward drag is the page's own and never moves the bar`() {
        val bar = bar()
        assertEquals("the page keeps the whole forward drag", 0f, bar.reveal(-80f), 0.001f)
        assertEquals("the bar is still standing", 1f, bar.shown, 0.001f)
    }

    @Test
    fun `a backward drag brings the bar back`() {
        val bar = bar().apply { hideNow() }
        val taken = bar.reveal(20f)
        assertEquals("the bar takes the whole backward drag", 20f, taken, 0.001f)
        assertEquals("the bar is 20 of 48 back", 20f / 48f, bar.shown, 0.001f)
    }

    @Test
    fun `the bar cannot overrun either end`() {
        val away = bar().apply { hideNow() }
        assertEquals("a backward drag at the top shows only the bar", 48f, away.reveal(999f), 0.001f)
        assertEquals(1f, away.shown, 0.001f)
        assertEquals("a standing bar has no room for a backward drag", 0f, away.reveal(40f), 0.001f)
        assertEquals("a forward drag takes nothing", 0f, away.reveal(-999f), 0.001f)
        assertEquals("and leaves the bar standing", 1f, away.shown, 0.001f)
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
    fun `the forward turn puts the bar away and the backward turn brings it back`() {
        assertFalse("a page forward hides the foot", ReadingBarRule.showsAfterTurn(4, 5))
        assertTrue("a page back shows the foot", ReadingBarRule.showsAfterTurn(5, 4))
        assertTrue("a settled page shows the foot", ReadingBarRule.showsAfterTurn(5, 5))
        assertFalse("a jump forward hides the foot", ReadingBarRule.showsAfterTurn(0, 300))
    }

    @Test
    fun `a bar with no measured height takes nothing`() {
        val bar = ReadingBarState().apply { hideNow() }
        assertEquals("the page keeps its whole drag", 0f, bar.reveal(40f), 0.001f)
        assertEquals("the bar stays away", 0f, bar.shown, 0.001f)
    }

    @Test
    fun `a release carries the finger's own speed`() {
        val at = 1_000_000_000L
        val samples = listOf(
            TimedDelta(20f, at),
            TimedDelta(20f, at + 16_000_000L),
            TimedDelta(20f, at + 32_000_000L),
        )
        assertEquals(
            "the finger's own speed",
            60f / 40f * 1000f / 48f,
            ReadingBarRule.releaseVelocity(samples, at + 40_000_000L, 48),
            0.001f,
        )
    }

    @Test
    fun `a stale release has no speed`() {
        val at = 1_000_000_000L
        val samples = listOf(TimedDelta(20f, at))
        assertEquals(0f, ReadingBarRule.releaseVelocity(samples, at + 200_000_000L, 48), 0f)
    }

    @Test
    fun `a bar with no height has no speed`() {
        val at = 1_000_000_000L
        val samples = listOf(TimedDelta(20f, at))
        assertEquals(0f, ReadingBarRule.releaseVelocity(samples, at + 8_000_000L, 0), 0f)
    }

    @Test
    fun `stop clears the finger's trail`() {
        var clock = 1_000_000_000L
        val bar = ReadingBarState(now = { clock }).apply {
            ownHeightPx = 48
            hideNow()
        }
        bar.reveal(20f)
        clock += 8_000_000L
        assertTrue("the release before the stop: " + bar.releaseVelocity(clock), bar.releaseVelocity(clock) > 0f)
        bar.stop()
        assertEquals("a new gesture starts with no speed", 0f, bar.releaseVelocity(clock), 0f)
    }
}
