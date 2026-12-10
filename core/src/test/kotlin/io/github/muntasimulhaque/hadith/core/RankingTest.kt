package io.github.muntasimulhaque.hadith.core

import org.junit.Assert.assertTrue
import org.junit.Test

class RankingTest {

    @Test
    fun `a chapter title weighs more than a body word`() {
        val term = SearchQuery.Term("revelation", prefix = false)
        val inChapter = Ranking.score(listOf(term), "", "a narration", "Revelation")
        val inBody = Ranking.score(listOf(term), "", "a revelation", "")
        assertTrue(inChapter > inBody)
    }

    @Test
    fun `a narration with the word twice beats one with it once`() {
        val term = SearchQuery.Term("prayer", prefix = false)
        val twice = Ranking.score(listOf(term), "", "prayer and prayer", "")
        val once = Ranking.score(listOf(term), "", "prayer", "")
        assertTrue(twice > once)
    }
    @Test
    fun `a quoted phrase counts as a phrase, not as separate words`() {
        val phrase = SearchQuery.Term("reward of deeds", prefix = false)
        val hit = Ranking.score(listOf(phrase), "", "The reward of deeds depends upon the intentions", "")
        val miss = Ranking.score(listOf(phrase), "", "The reward is in the deeds", "")
        assertTrue(hit > miss)
        assertTrue(hit > 0)
    }
}
