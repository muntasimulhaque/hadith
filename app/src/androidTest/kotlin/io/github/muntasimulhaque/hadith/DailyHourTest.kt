package io.github.muntasimulhaque.hadith

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test

/**
 * The daily page's Time row must open the hour picker, not close the page.
 *
 * The row is a child of the daily sheet, and the picker is pushed on top of
 * it; a tap on the row must leave the reader on the picker, and the picker's
 * own line is the proof. Runs on the owner's emulator only; it never gates a
 * build (owner decision, 1.4).
 */
class DailyHourTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun awaitReading() {
        rule.waitUntil(60_000) {
            rule.onAllNodes(hasContentDescription("Next hadith")).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun theTimeRowOpensTheHourPicker() {
        awaitReading()
        rule.onNodeWithContentDescription("Settings").performClick()
        rule.waitUntil(10_000) {
            rule.onAllNodes(hasText("Daily hadith")).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNode(hasText("Daily hadith") and hasClickAction())
            .performScrollTo()
            .performClick()
        rule.waitUntil(10_000) {
            rule.onAllNodes(hasText("Time")).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNode(hasText("Time") and hasClickAction()).performClick()
        rule.waitUntil(10_000) {
            rule.onAllNodes(hasText("The hadith arrives around this hour.")).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("The hadith arrives around this hour.").assertIsDisplayed()
    }
}
