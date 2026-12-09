package io.github.muntasimulhaque.hadith

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Every settled decision names its version: `owner decision, 0.3`, never a
 * bare tag that names no version and nothing a later reader can find in
 * `git log` (owner decision, 0.3).
 */
class DecisionTagTest {

    @Test
    fun `every owner decision names its version`() {
        val root = File(System.getProperty("user.dir") ?: ".").let { if (it.name == "app") it.parentFile else it }
        val allowed = listOf(".git", "build", ".gradle", ".kotlin", "raw")
        val skippedFiles = setOf("AGENTS.md", "RELEASES.md", "DecisionTagTest.kt")
        val offenders = ArrayList<String>()
        val plain = Regex("owner decision")
        val tagged = Regex("owner decision, \\d+\\.\\d+")
        root.walkTopDown()
            .onEnter { it.name !in allowed }
            .filter { it.isFile && it.name !in skippedFiles }
            .filter { it.extension in setOf("kt", "kts", "md", "toml", "yml", "yaml", "xml", "sh", "html") }
            .forEach { file ->
                val text = runCatching { file.readText() }.getOrDefault("")
                val all = plain.findAll(text).count()
                val versioned = tagged.findAll(text).count()
                if (all != versioned) {
                    offenders.add(file.relativeTo(root).path + " (" + versioned + " of " + all + " tagged)")
                }
            }
        assertTrue("an owner decision with no version in: " + offenders.joinToString(", "), offenders.isEmpty())
    }
}
