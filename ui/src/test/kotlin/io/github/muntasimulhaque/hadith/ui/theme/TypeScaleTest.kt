package io.github.muntasimulhaque.hadith.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The reading's scale stays in its lanes: the five steps move every line of
 * the page, the chapter head is the body's size at each step, and the English
 * stays a translation rather than a second body (owner decision, 0.6).
 */
class TypeScaleTest {

    @Test
    fun `the chapter head is the body at every step`() {
        for (step in 1..5) {
            assertEquals(readingEnglish(step).fontSize.value, chapterEnglish(step).fontSize.value)
            assertEquals(readingArabic(step).fontSize.value, chapterArabic(step).fontSize.value)
        }
    }

    @Test
    fun `the five steps rise and the third is the default reading`() {
        assertEquals(listOf(14f, 15f, 16f, 18f, 20f), Steps.english)
        assertEquals(listOf(20f, 23f, 26f, 29f, 32f), Steps.arabic)
        assertEquals(16f, Steps.englishSize(3))
        assertEquals(26f, Steps.arabicSize(3))
    }

    @Test
    fun `the translation sits below the Arabic at every step`() {
        for (step in 1..5) {
            val ratio = Steps.englishSize(step) / Steps.arabicSize(step)
            assertTrue("step " + step + " ratio " + ratio, ratio in 0.55f..0.70f)
        }
    }

    @Test
    fun `the Arabic leading clears the diacritics`() {
        for (step in 1..5) {
            val style = readingArabic(step)
            assertTrue(style.lineHeight.value / style.fontSize.value >= 1.7f)
        }
    }

    @Test
    fun `a tool does not take the reading's largest step`() {
        assertTrue(uiSnippetEnglish().fontSize.value < readingEnglish(5).fontSize.value)
        assertTrue(uiSnippetArabic().fontSize.value < readingArabic(5).fontSize.value)
        assertTrue(uiListArabic().fontSize.value < readingArabic(5).fontSize.value)
    }
}
