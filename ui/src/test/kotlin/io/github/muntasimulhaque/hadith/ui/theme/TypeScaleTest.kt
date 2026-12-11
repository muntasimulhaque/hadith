package io.github.muntasimulhaque.hadith.ui.theme

import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The reading's scale stays in its lanes: the five steps move every line of the
 * page, the chapter's Arabic is the body in its bold cut, its English is the
 * body a little firmer, and the page's four vertical measures keep their order
 * at every step (owner decision, 0.9; 0.8; 0.7; 0.6).
 */
class TypeScaleTest {

    @Test
    fun `the chapter's Arabic is the body in its bold cut`() {
        for (step in 1..5) {
            assertEquals(
                "step " + step + " size",
                readingArabic(step).fontSize.value,
                chapterArabic(step).fontSize.value,
            )
            assertEquals("step " + step + " weight", FontWeight.Bold, chapterArabic(step).fontWeight)
            val leading = chapterArabic(step).lineHeight.value / chapterArabic(step).fontSize.value
            assertTrue("step " + step + " leading " + leading, leading in 1.35f..1.45f)
        }
    }

    @Test
    fun `the chapter's English is the body a little firmer`() {
        for (step in 1..5) {
            assertEquals(readingEnglish(step).fontSize.value, chapterEnglish(step).fontSize.value)
            assertEquals(FontWeight.SemiBold, chapterEnglish(step).fontWeight)
            val leading = chapterEnglish(step).lineHeight.value / chapterEnglish(step).fontSize.value
            assertTrue("step " + step + " leading " + leading, leading in 1.30f..1.40f)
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
    fun `the page's gaps keep their order at every step`() {
        for (step in 1..5) {
            val arabicLineExtra = readingArabic(step).lineHeight.value - readingArabic(step).fontSize.value
            val englishLineExtra = readingEnglish(step).lineHeight.value - readingEnglish(step).fontSize.value
            assertTrue("step " + step + " Arabic paragraph over its line", arabicParagraphGap(step).value > arabicLineExtra)
            assertTrue("step " + step + " English paragraph over its line", englishParagraphGap(step).value > englishLineExtra)
            assertTrue("step " + step + " language over English paragraph", languageGap(step).value > englishParagraphGap(step).value)
            assertTrue("step " + step + " section over paragraph", chapterTopGap(step).value > arabicParagraphGap(step).value)
            assertTrue("step " + step + " chapter foot over paragraph", chapterBottomGap(step).value > arabicParagraphGap(step).value)
            assertTrue("step " + step + " running head over paragraph", runningHeadGap(step).value > arabicParagraphGap(step).value)
            assertTrue("step " + step + " heading pair is tight", chapterLanguageGap(step).value < englishParagraphGap(step).value)
        }
    }

    @Test
    fun `a tool does not take the reading's largest step`() {
        assertTrue(uiSnippetEnglish().fontSize.value < readingEnglish(5).fontSize.value)
        assertTrue(uiSnippetArabic().fontSize.value < readingArabic(5).fontSize.value)
        assertTrue(uiListArabic().fontSize.value < readingArabic(5).fontSize.value)
    }
}
