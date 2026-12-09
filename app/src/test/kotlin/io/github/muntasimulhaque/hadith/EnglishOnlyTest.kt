package io.github.muntasimulhaque.hadith

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The app speaks one language, and the tree says so.
 *
 * A values-bn folder, a language row, or a Bengali letter in a string would be
 * the app promising a language it does not carry; this test fails the build
 * over any of them (owner decision, 0.1).
 */
class EnglishOnlyTest {

    @Test
    fun `no module carries a second language's strings`() {
        val root = File(System.getProperty("user.dir")).let { if (it.name == "app") it.parentFile else it }
        val offenders = ArrayList<String>()
        root.walkTopDown()
            .onEnter { it.name != "build" && it.name != ".gradle" && it.name != ".git" }
            .filter { it.isDirectory && it.name.startsWith("values-") && it.name != "values-night" }
            .forEach { offenders.add(it.relativeTo(root).path) }
        assertTrue("a second language's strings: " + offenders.joinToString(", "), offenders.isEmpty())
    }

    @Test
    fun `no string resource carries a Bengali letter`() {
        val root = File(System.getProperty("user.dir")).let { if (it.name == "app") it.parentFile else it }
        val offenders = ArrayList<String>()
        root.walkTopDown()
            .onEnter { it.name != "build" && it.name != ".gradle" && it.name != ".git" }
            .filter { it.isFile && it.name == "strings.xml" }
            .forEach { file ->
                val text = file.readText()
                if (text.any { it in '\u0980'..'\u09FF' }) offenders.add(file.relativeTo(root).path)
            }
        assertTrue("Bengali in: " + offenders.joinToString(", "), offenders.isEmpty())
    }

    @Test
    fun `no language selector survives`() {
        val root = File(System.getProperty("user.dir")).let { if (it.name == "app") it.parentFile else it }
        val offenders = ArrayList<String>()
        root.walkTopDown()
            .onEnter { it.name != "build" && it.name != ".gradle" && it.name != ".git" }
            // The shipping sources only: this test's own patterns are not the
            // app's words. Slashes normalized for Windows (owner decision, 0.3).
            .filter { it.isFile && it.path.replace('\\', '/').contains("/src/main/") && (it.extension == "kt" || it.name == "strings.xml") }
            .forEach { file ->
                val text = file.readText()
                if (Regex("settings_language|setLanguage|rememberLocalizedContext|values-bn").containsMatchIn(text)) {
                    offenders.add(file.relativeTo(root).path)
                }
            }
        assertTrue("a language selector's remains: " + offenders.joinToString(", "), offenders.isEmpty())
    }
}
