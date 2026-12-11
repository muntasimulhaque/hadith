package io.github.muntasimulhaque.hadith

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Ink is type, and the accent is the only field.
 *
 * Two accents are one too many, and a block of near black is loud on a page of
 * paper. The chosen word, the chosen hour, the switch that is on, the theme's
 * ring, the saved mark, the snackbar, and the one filled act all wear the teal,
 * so no surface in the app is filled with the ink; a wash of ink at a few
 * percent is still a wash and stays. This test reads the modules' own Kotlin,
 * because the rule is about what the code draws, and a color role that is only
 * painted cannot be measured from a JVM (owner decision, 1.0).
 */
class NoInkFillTest {

    @Test
    fun `no surface in the app is filled with the ink`() {
        val root = File(System.getProperty("user.dir")).let { if (it.name == "app") it.parentFile else it }
        val modules = listOf(
            "ui/src/main",
            "feature-reading/src/main",
            "feature-search/src/main",
            "feature-browse/src/main",
            "feature-settings/src/main",
            "app/src/main",
        )
        val offenders = ArrayList<String>()
        for (module in modules) {
            File(root, module).walkTopDown()
                .filter { it.isFile && it.extension == "kt" }
                .forEach { file ->
                    file.readLines().forEachIndexed { index, line ->
                        val filled = line.contains("background(") ||
                            line.contains("TrackColor") ||
                            line.contains("primary =")
                        val ink = line.contains("palette.ink") ||
                            line.contains("PaperInk") ||
                            line.contains("NightInk")
                        if (filled && ink && !line.contains(".copy(")) {
                            offenders.add(file.relativeTo(root).path + ":" + (index + 1) + " " + line.trim())
                        }
                    }
                }
        }
        assertTrue(
            "the ink is filled here: " + offenders.joinToString(", "),
            offenders.isEmpty(),
        )
    }
}
