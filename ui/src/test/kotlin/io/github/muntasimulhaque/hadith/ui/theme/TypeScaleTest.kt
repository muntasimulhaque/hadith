package io.github.muntasimulhaque.hadith.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The reading's two scales stay in their lanes: the five steps move the
 * hadith body, and an editorial heading keeps its size at every step, so a
 * chapter can never outgrow its book (owner decision, 0.5).
 */
class TypeScaleTest {

    @Test
    fun `a chapter never outgrows its book`() {
        assertTrue(bookEnglish().fontSize.value > chapterEnglish().fontSize.value)
        assertTrue(bookArabic().fontSize.value > chapterArabic().fontSize.value)
        for (step in 1..5) {
            assertTrue(readingEnglish(step).fontSize.value >= chapterEnglish().fontSize.value)
            assertTrue(readingArabic(step).fontSize.value >= chapterArabic().fontSize.value)
        }
    }

    @Test
    fun `the five steps rise and the third is the default reading`() {
        assertEquals(listOf(15f, 16f, 18f, 20f, 23f), Steps.english)
        assertEquals(listOf(20f, 23f, 26f, 29f, 32f), Steps.arabic)
        assertEquals(18f, Steps.englishSize(3))
        assertEquals(26f, Steps.arabicSize(3))
    }

    @Test
    fun `a tool does not take the reading's largest step`() {
        assertTrue(uiSnippetEnglish().fontSize.value < readingEnglish(5).fontSize.value)
        assertTrue(uiSnippetArabic().fontSize.value < readingArabic(5).fontSize.value)
        assertTrue(uiListArabic().fontSize.value < readingArabic(5).fontSize.value)
    }
}
