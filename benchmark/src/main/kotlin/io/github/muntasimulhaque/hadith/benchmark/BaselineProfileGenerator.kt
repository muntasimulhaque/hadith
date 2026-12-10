package io.github.muntasimulhaque.hadith.benchmark

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The critical journey the baseline profile is cut from: a cold start to the
 * reading, the search sheet, Contents, the reading settings, and a scroll.
 * Run by hand on the owner's emulator
 * (`./gradlew :app:generateBaselineProfile`); it never gates a build (owner
 * decision, 0.3). The doors are the pill's own names, so a renamed door
 * renames a step here in the same change (owner decision, 0.5).
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() = rule.collect(
        packageName = "io.github.muntasimulhaque.hadith",
        profileBlock = {
            pressHome()
            startActivityAndWait()
            device.wait(Until.hasObject(By.desc("Search")), 15_000)
            device.findObject(By.desc("Search"))?.click()
            device.waitForIdle()
            device.findObject(By.desc("Close"))?.click()
            device.waitForIdle()
            device.findObject(By.desc("Contents"))?.click()
            device.waitForIdle()
            device.findObject(By.desc("Close"))?.click()
            device.waitForIdle()
            device.findObject(By.desc("Text settings"))?.click()
            device.waitForIdle()
            device.findObject(By.desc("Close"))?.click()
            device.waitForIdle()
            val width = device.displayWidth
            val height = device.displayHeight
            repeat(2) {
                device.swipe(width / 2, height * 3 / 4, width / 2, height / 2, 20)
                device.waitForIdle()
            }
        },
    )
}
