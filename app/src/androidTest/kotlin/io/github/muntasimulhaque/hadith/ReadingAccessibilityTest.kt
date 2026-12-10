package io.github.muntasimulhaque.hadith

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEditable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * The reading under an accessibility audit: every target the reader touches
 * is at least 48 dp, chapter and book heads speak as headings, and the word
 * that confirms a copy is announced. Runs on the owner's emulator only; it
 * never gates a build (owner decision, 0.3).
 */
class ReadingAccessibilityTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun awaitReading() {
        rule.waitUntil(60_000) {
            rule.onAllNodes(hasAnyCollectionTitleText()).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun hasAnyCollectionTitleText() =
        androidx.compose.ui.test.hasText("Sahih al-Bukhari") or androidx.compose.ui.test.hasText("Sahih Muslim")

    @Test
    fun theReadingDoorsAreAtLeast48dp() {
        awaitReading()
        rule.onNodeWithContentDescription("Contents").assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
        rule.onNodeWithContentDescription("Search").assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
        rule.onNodeWithContentDescription("Text settings").assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)

        rule.onNodeWithContentDescription("Search").performClick()
        rule.onNode(isEditable()).performTextInput("a")

        rule.onNodeWithContentDescription("Clear the text")
            .assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
        for (label in listOf("All", "Sahih al-Bukhari", "Sahih Muslim")) {
            // The chip is its own merged node, and the bar's title says
            // "Sahih al-Bukhari" too: the Selected property names the chip
            // (owner decision, 0.3).
            val chipMatcher = hasText(label) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)
            // Index, not identity: semantics nodes are rebuilt on every
            // query, so the same selector must pick the chip again (0.3).
            val chips = rule.onAllNodes(chipMatcher)
            assertEquals("one chip named " + label, 1, chips.fetchSemanticsNodes().size)
            chips[0].assertHeightIsAtLeast(48.dp)
        }
    }

    @Test
    fun chapterHeadsAreHeadings() {
        awaitReading()
        val heading = SemanticsMatcher.expectValue(SemanticsProperties.Heading, Unit)
        // The bar can appear a frame before the list's first items compose
        // (owner decision, 0.3).
        rule.waitUntil(30_000) { rule.onAllNodes(heading).fetchSemanticsNodes().isNotEmpty() }
        assertTrue(rule.onAllNodes(heading).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun copiedIsALiveRegion() {
        awaitReading()
        // The hadith's transparent door names the action; the narration's own
        // text nodes stay separate for TalkBack (owner decision, 0.4).
        val rows = rule.onAllNodes(hasContentDescription("Actions for hadith", substring = true))
        rule.waitUntil(30_000) { rows.fetchSemanticsNodes().isNotEmpty() }
        rows.onFirst().performClick()

        rule.onNodeWithText("Copy").performClick()

        val copied = rule.onNodeWithText("Copied").fetchSemanticsNode()
        assertEquals(
            LiveRegionMode.Polite,
            copied.config.getOrNull(SemanticsProperties.LiveRegion),
        )
        assertTrue(
            rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick))
                .fetchSemanticsNodes().isNotEmpty(),
        )
    }

    @Test
    fun theTextSizeRowSpeaksEachStep() {
        awaitReading()
        rule.onNodeWithContentDescription("Text settings").performClick()
        val steps = rule.onAllNodes(hasContentDescription("Text size ", substring = true))
        rule.waitUntil(10_000) { steps.fetchSemanticsNodes().size == 5 }
        assertEquals(5, steps.fetchSemanticsNodes().size)
        rule.onNodeWithContentDescription("Close").assertHeightIsAtLeast(48.dp).performClick()
    }
}
