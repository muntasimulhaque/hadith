package io.github.muntasimulhaque.hadith

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * User-facing words live in the `strings.xml` of the module that draws them,
 * nowhere in Kotlin: no composable draws a string literal, and no label for
 * an action is written in Kotlin (owner decision, 0.3).
 */
class CopyParityTest {

    // A boundary before Text, so newPlainText( is not a composable (0.3).
    private val drawnText = Regex("""(?<![A-Za-z])Text\(\s*(text\s*=\s*)?"([^"]{3,})"""")
    private val labelArgument = Regex("""(onClickLabel|contentDescription|paneTitle|stateDescription)\s*=\s*"([^"]+)"""")

    @Test
    fun `no composable draws a string literal`() {
        val offenders = offenders { line -> drawnText.find(line) }
        assertTrue("a string drawn in Kotlin at: " + offenders.joinToString(", "), offenders.isEmpty())
    }

    @Test
    fun `no label for an action is written in Kotlin`() {
        val offenders = offenders { line -> labelArgument.find(line) }
        assertTrue("an action label written in Kotlin at: " + offenders.joinToString(", "), offenders.isEmpty())
    }

    private fun offenders(matches: (String) -> MatchResult?): List<String> {
        val root = File(System.getProperty("user.dir") ?: ".").let { if (it.name == "app") it.parentFile else it }
        val found = ArrayList<String>()
        root.walkTopDown()
            .onEnter { it.name != "build" && it.name != ".gradle" && it.name != ".git" && it.name != ".kotlin" }
            // Slashes normalized: on Windows the separator is a backslash
            // and a forward-slash check would scan nothing at all (0.3).
            .filter { it.isFile && it.extension == "kt" && it.path.replace('\\', '/').contains("/src/main/") }
            .forEach { file ->
                file.readLines().forEachIndexed { index, line ->
                    val hit = matches(line) ?: return@forEachIndexed
                    val literal = hit.groupValues.last()
                    if (literal.any { it.isLetter() }) {
                        found.add(file.relativeTo(root).path + ":" + (index + 1))
                    }
                }
            }
        return found
    }
}
