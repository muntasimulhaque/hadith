package io.github.muntasimulhaque.hadith.benchmark

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The fling the reading promises: the first screenful, a scroll down through
 * a chapter, and a scroll back. The 95 percent within 16.7 ms target is read
 * from this metric on the owner's emulator (owner decision, 0.4).
 */
@RunWith(AndroidJUnit4::class)
class ReadingBenchmark {

    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun readingFling() = rule.measureRepeated(
        packageName = "io.github.muntasimulhaque.hadith",
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.DEFAULT,
        iterations = 5,
        setupBlock = {
            pressHome()
            startActivityAndWait()
            device.wait(Until.hasObject(By.desc("Search")), 15_000)
        },
        measureBlock = {
            val width = device.displayWidth
            val height = device.displayHeight
            repeat(3) {
                device.swipe(width / 2, height * 3 / 4, width / 2, height / 4, 24)
                device.waitForIdle()
                device.swipe(width / 2, height / 4, width / 2, height * 3 / 4, 24)
                device.waitForIdle()
            }
        },
    )
}
