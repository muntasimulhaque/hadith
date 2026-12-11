package io.github.muntasimulhaque.hadith

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEditable
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * The reading under an accessibility audit: the page's one bar is reachable
 * and at least 48 dp, the chapter head speaks as a heading, the text size row
 * names each of its five steps, and Back returns to the sheet that opened the
 * hadith. Runs on the owner's emulator only; it never gates a build (owner
 * decision, 0.3; 0.7; 0.8).
 */
class ReadingAccessibilityTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun awaitReading() {
        rule.waitUntil(60_000) {
            rule.onAllNodes(hasContentDescription("Next hadith")).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun thePageBarAndItsControlsAreAtLeast48dp() {
        awaitReading()
        for (label in listOf("Previous hadith", "Next hadith", "Contents", "Search", "Save", "Share", "Settings")) {
            rule.onNodeWithContentDescription(label)
                .assertHeightIsAtLeast(48.dp)
                .assertWidthIsAtLeast(48.dp)
        }
    }

    @Test
    fun theChapterHeadIsAHeading() {
        awaitReading()
        // The chapter head stands on the chapter's first page, so the test
        // walks to one by reference instead of trusting where the reading was
        // left (owner decision, 0.6).
        rule.onNodeWithContentDescription("Search").performClick()
        rule.onNode(isEditable()).performTextInput("Bukhari 1")
        rule.waitUntil(15_000) {
            rule.onAllNodes(hasText("Go to Bukhari 1")).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Go to Bukhari 1").performClick()
        val heading = SemanticsMatcher.expectValue(SemanticsProperties.Heading, Unit)
        rule.waitUntil(30_000) { rule.onAllNodes(heading).fetchSemanticsNodes().isNotEmpty() }
        assertTrue(rule.onAllNodes(heading).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun theTextSizeRowSpeaksEachStep() {
        awaitReading()
        rule.onNodeWithContentDescription("Settings").performClick()
        val steps = rule.onAllNodes(hasContentDescription("Text size ", substring = true))
        rule.waitUntil(10_000) { steps.fetchSemanticsNodes().size == 5 }
        assertEquals(5, steps.fetchSemanticsNodes().size)
    }

    @Test
    fun theSheetHandleClosesTheSheet() {
        awaitReading()
        rule.onNodeWithContentDescription("Settings").performClick()
        rule.waitUntil(10_000) {
            rule.onAllNodes(hasContentDescription("Close")).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithContentDescription("Close").assertHeightIsAtLeast(48.dp).performClick()
        rule.waitUntil(10_000) {
            rule.onAllNodes(hasContentDescription("Close")).fetchSemanticsNodes().isEmpty()
        }
        assertTrue(rule.onAllNodes(hasText("Sahih al-Bukhari", substring = true)).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun backFromAHadithReturnsToTheSheetThatOpenedIt() {
        awaitReading()
        rule.onNodeWithContentDescription("Search").performClick()
        rule.onNode(isEditable()).performTextInput("Bukhari 1")
        rule.waitUntil(15_000) {
            rule.onAllNodes(hasText("Go to Bukhari 1")).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Go to Bukhari 1").performClick()
        rule.waitUntil(30_000) {
            rule.onAllNodes(hasContentDescription("Next hadith")).fetchSemanticsNodes().isNotEmpty()
        }
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitUntil(15_000) {
            rule.onAllNodes(hasText("Go to Bukhari 1")).fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(rule.onAllNodes(hasText("Go to Bukhari 1")).fetchSemanticsNodes().isNotEmpty())
    }
}
