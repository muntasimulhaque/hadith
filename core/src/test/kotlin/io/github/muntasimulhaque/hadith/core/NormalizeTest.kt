package io.github.muntasimulhaque.hadith.core

import org.junit.Assert.assertEquals
import org.junit.Test

class NormalizeTest {

    @Test
    fun `a fatha on a letter is removed`() {
        assertEquals("حدثنا", Normalize.arabic("حَدَّثَنَا"))
    }

    @Test
    fun `every alef form folds to bare alef`() {
        assertEquals("الاعمال", Normalize.arabic("الأَعْمَال"))
        assertEquals("ايمان", Normalize.arabic("إِيمَان"))
        assertEquals("ايات", Normalize.arabic("آيَات"))
    }

    @Test
    fun `alef maqsura folds to ya and ta marbuta to ha`() {
        assertEquals("يحيي", Normalize.arabic("يحيى"))
        assertEquals("صلاه", Normalize.arabic("صلاة"))
    }

    @Test
    fun `the lam alef ligature unfolds to two letters`() {
        assertEquals("لا", Normalize.arabic("\uFEFB"))
    }

    @Test
    fun `tatweel is removed and whitespace collapses`() {
        assertEquals("باب كيف", Normalize.arabic("بابـــ   كيف"))
    }

    @Test
    fun `english lowercases and trims`() {
        assertEquals("the reward of deeds", Normalize.english("  The Reward   of Deeds "))
    }

    @Test
    fun `bangla digits become ascii digits`() {
        assertEquals("7563", SearchQuery.asciiDigits("৭৫৬৩"))
    }

    @Test
    fun `a word keeps its run and its own rule`() {
        val words = Normalize.words("قال The 12")
        assertEquals(3, words.size)
        assertEquals("قال", words[0].text)
        assertEquals("the", words[1].text)
        assertEquals("12", words[2].text)
    }

    @Test
    fun `a bengali vowel sign survives normalization`() {
        assertEquals("করেন", Normalize.bangla("করেন"))
        assertEquals("করন", Normalize.bangla("করন"))
    }
}
