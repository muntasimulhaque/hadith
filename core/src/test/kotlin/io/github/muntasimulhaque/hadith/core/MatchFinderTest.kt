package io.github.muntasimulhaque.hadith.core

import org.junit.Assert.assertEquals
import org.junit.Test

class MatchFinderTest {

    @Test
    fun `a diacritic free term finds the diacritic heavy word`() {
        val text = "حَدَّثَنَا عُمَرُ"
        val ranges = MatchFinder.ranges(text, listOf(SearchQuery.Term("عمر", prefix = false)))
        assertEquals(1, ranges.size)
    }

    @Test
    fun `a prefix term finds every word that starts with it`() {
        val text = "Reward rewarded rewarding"
        val ranges = MatchFinder.ranges(text, listOf(SearchQuery.Term("reward", prefix = true)))
        assertEquals(3, ranges.size)
    }

    @Test
    fun `the article does not hide a found word`() {
        val ranges = MatchFinder.ranges("الصَّلاَةُ خير", listOf(SearchQuery.Term("صلاه", prefix = false)))
        assertEquals(1, ranges.size)
    }

    @Test
    fun `ranges never overlap and come in order`() {
        val text = "the reward of deeds"
        val ranges = MatchFinder.ranges(
            text,
            listOf(SearchQuery.Term("reward", prefix = false), SearchQuery.Term("deeds", prefix = false)),
        )
        assertEquals(2, ranges.size)
        assertEquals(true, ranges[0].last < ranges[1].first)
    }
    @Test
    fun `a quoted phrase spans its words`() {
        val text = "The reward of deeds depends upon the intentions"
        val ranges = MatchFinder.ranges(
            text,
            listOf(SearchQuery.Term("reward of deeds", prefix = false)),
        )
        assertEquals(1, ranges.size)
        assertEquals("reward of deeds", text.substring(ranges[0].first, ranges[0].last + 1))
    }
}
