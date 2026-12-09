package io.github.muntasimulhaque.hadith.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The contrast targets the theme promises, measured: the reading ink clears
 * 7 to 1 on its ground, and the muted ink and the rubric clear 4.5 to 1
 * (owner decision, 0.3).
 */
class ContrastTest {

    private fun ratio(a: Color, b: Color): Float {
        val light = maxOf(a.luminance(), b.luminance())
        val dark = minOf(a.luminance(), b.luminance())
        return (light + 0.05f) / (dark + 0.05f)
    }

    @Test
    fun `the paper's words clear their contrast targets`() {
        assertTrue("reading ink " + ratio(PaperReadingInk, PaperBackground), ratio(PaperReadingInk, PaperBackground) >= 7.0f)
        assertTrue("muted " + ratio(PaperMuted, PaperBackground), ratio(PaperMuted, PaperBackground) >= 4.5f)
        assertTrue("rubric " + ratio(PaperRubric, PaperBackground), ratio(PaperRubric, PaperBackground) >= 4.5f)
        assertTrue("ink " + ratio(PaperInk, PaperBackground), ratio(PaperInk, PaperBackground) >= 7.0f)
    }

    @Test
    fun `the night's words clear their contrast targets`() {
        assertTrue("reading ink " + ratio(NightReadingInk, NightBackground), ratio(NightReadingInk, NightBackground) >= 7.0f)
        assertTrue("muted " + ratio(NightMuted, NightBackground), ratio(NightMuted, NightBackground) >= 4.5f)
        assertTrue("rubric " + ratio(NightRubric, NightBackground), ratio(NightRubric, NightBackground) >= 4.5f)
        assertTrue("ink " + ratio(NightInk, NightBackground), ratio(NightInk, NightBackground) >= 7.0f)
    }
}
