package io.github.muntasimulhaque.hadith.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.sqrt

/**
 * The launcher's mark is the store's mark at the launcher's own window.
 *
 * A launcher draws the inner 72 of an adaptive layer's 108 units and masks
 * away the rest, so a foreground drawn on the store icon's grid arrives at 1.5
 * times the store's proportion. The foreground is therefore drawn at 72/108
 * about the canvas center, and this test reads the generated vector itself,
 * because that file is what the launcher draws (owner decision, 1.0; 1.1
 * enlarged the mark by a tenth and gave the notification a solid silhouette).
 */
class LauncherIconTest {

    private val root = File(System.getProperty("user.dir")).let {
        if (it.name == "tools") it.parentFile else it
    }

    /** The first path's box on the generated vector's own grid. */
    private fun box(path: String): List<Double> {
        val file = File(root, "app/src/main/res/drawable/" + path)
        val data = Regex("android:pathData=\"([^\"]+)\"")
            .findAll(file.readText())
            .first()
            .groupValues[1]
        // M, L, Q, Q, L carry x then y in every pair, so the numbers alternate.
        val numbers = Regex("-?\\d+(?:\\.\\d+)?")
            .findAll(data)
            .map { it.value.toDouble() }
            .toList()
        val xs = numbers.filterIndexed { index, _ -> index % 2 == 0 }
        val ys = numbers.filterIndexed { index, _ -> index % 2 == 1 }
        return listOf(xs.min(), xs.max(), ys.min(), ys.max())
    }

    /** How many paths a generated vector carries. */
    private fun paths(path: String): Int {
        val file = File(root, "app/src/main/res/drawable/" + path)
        return Regex("android:pathData=\"").findAll(file.readText()).count()
    }

    @Test
    fun `the launcher's arch is the store's arch inside the visible window`() {
        val window = 72.0 / 108.0
        val (left, right, top, bottom) = box("ic_launcher_foreground.xml")
        assertEquals("the arch is 44 of the store's units wide", 44 * window, right - left, 0.02)
        assertEquals("the arch is 58.3 of the store's units tall", 58.3 * window, bottom - top, 0.02)
        assertEquals("the arch is centered on the canvas", 54.0, (left + right) / 2, 0.02)
    }

    @Test
    fun `the mark stands inside the safe circle`() {
        val (left, right, top, bottom) = box("ic_launcher_foreground.xml")
        val far = listOf(left to top, left to bottom, right to top, right to bottom)
            .maxOf { (x, y) -> sqrt((x - 54) * (x - 54) + (y - 54) * (y - 54)) }
        assertTrue("the mark is inside the 66 dp safe circle: " + far, far < 33.0)
    }

    @Test
    fun `the monochrome layer carries the same mark`() {
        assertEquals(
            "the themed icon is the same drawing as the launcher's",
            box("ic_launcher_foreground.xml"),
            box("ic_launcher_monochrome.xml"),
        )
    }

    @Test
    fun `the notification is one solid arch that fills its own square`() {
        val (left, right, top, bottom) = box("ic_mark.xml")
        assertEquals("the icon is 20 of its 24 units wide", 20.0, right - left, 0.02)
        assertEquals("the icon is 21.5 of its 24 units tall", 21.5, bottom - top, 0.02)
        assertEquals("the icon is centered", 12.0, (left + right) / 2, 0.02)
        assertEquals("the mark is a silhouette, not an outline and a bar", 1, paths("ic_mark.xml"))
    }

    @Test
    fun `the splash draws the store's arch whole`() {
        val (left, right, top, bottom) = box("ic_splash.xml")
        assertEquals("the arch is 44 of the store's units wide", 44.0, right - left, 0.02)
        assertEquals("the arch is 58.3 of the store's units tall", 58.3, bottom - top, 0.02)
        assertEquals("the arch is centered", 54.0, (left + right) / 2, 0.02)
    }

    @Test
    fun `the night splash is the same arch`() {
        assertEquals(
            "the night splash is not a second drawing",
            box("ic_splash.xml"),
            box("../drawable-night/ic_splash.xml"),
        )
    }
}
