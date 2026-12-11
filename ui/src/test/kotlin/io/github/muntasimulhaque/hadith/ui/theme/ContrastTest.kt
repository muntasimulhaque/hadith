package io.github.muntasimulhaque.hadith.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The contrast targets the theme promises, measured: the reading ink clears
 * 7 to 1 on its ground, the muted ink and the teal clear 4.5 to 1, and a field
 * of the accent carries the page's ground at 7 to 1, so the accent is never a
 * low-contrast fill (owner decision, 0.3; 0.6; 1.0).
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
        assertTrue("teal " + ratio(PaperTeal, PaperBackground), ratio(PaperTeal, PaperBackground) >= 4.5f)
        assertTrue("ink " + ratio(PaperInk, PaperBackground), ratio(PaperInk, PaperBackground) >= 7.0f)
    }

    @Test
    fun `the night's words clear their contrast targets`() {
        assertTrue("reading ink " + ratio(NightReadingInk, NightBackground), ratio(NightReadingInk, NightBackground) >= 7.0f)
        assertTrue("muted " + ratio(NightMuted, NightBackground), ratio(NightMuted, NightBackground) >= 4.5f)
        assertTrue("teal " + ratio(NightTeal, NightBackground), ratio(NightTeal, NightBackground) >= 4.5f)
        assertTrue("ink " + ratio(NightInk, NightBackground), ratio(NightInk, NightBackground) >= 7.0f)
    }

    @Test
    fun `the control boundaries clear three to one on both grounds`() {
        assertTrue(
            "light control on paper " + ratio(ControlOutline, PaperBackground),
            ratio(ControlOutline, PaperBackground) >= 3.0f,
        )
        assertTrue(
            "light control on the sheet " + ratio(ControlOutline, PaperSurface),
            ratio(ControlOutline, PaperSurface) >= 3.0f,
        )
        assertTrue(
            "night control on the page " + ratio(ControlOutline, NightBackground),
            ratio(ControlOutline, NightBackground) >= 3.0f,
        )
        assertTrue(
            "night control on the sheet " + ratio(ControlOutline, NightSurface),
            ratio(ControlOutline, NightSurface) >= 3.0f,
        )
    }

    @Test
    fun `the words on the sheet surfaces clear their targets too`() {
        assertTrue(ratio(PaperReadingInk, PaperSurface) >= 7.0f)
        assertTrue(ratio(PaperMuted, PaperSurface) >= 4.5f)
        assertTrue(ratio(PaperTeal, PaperSurface) >= 4.5f)
        assertTrue(ratio(NightReadingInk, NightSurface) >= 7.0f)
        assertTrue(ratio(NightMuted, NightSurface) >= 4.5f)
        assertTrue(ratio(NightTeal, NightSurface) >= 4.5f)
    }

    @Test
    fun `a field of the accent carries the ground`() {
        assertTrue(
            "paper on the teal " + ratio(PaperBackground, PaperTeal),
            ratio(PaperBackground, PaperTeal) >= 7.0f,
        )
        assertTrue(
            "the night's ground on the night's teal " + ratio(NightBackground, NightTeal),
            ratio(NightBackground, NightTeal) >= 7.0f,
        )
        assertTrue(
            "the accent on its own wash " + ratio(PaperTeal, LightPalette.tealSelected),
            ratio(PaperTeal, LightPalette.tealSelected) >= 4.5f,
        )
        assertTrue(
            "the night's accent on its wash " + ratio(NightTeal, DarkPalette.tealSelected),
            ratio(NightTeal, DarkPalette.tealSelected) >= 4.5f,
        )
    }
}
