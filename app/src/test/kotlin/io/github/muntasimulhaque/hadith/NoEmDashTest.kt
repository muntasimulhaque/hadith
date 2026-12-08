package io.github.muntasimulhaque.hadith

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** No em dash, anywhere (AGENTS.md, Style). The build fails over one. */
class NoEmDashTest {

    @Test
    fun `no file in the repository carries an em dash`() {
        val root = File(System.getProperty("user.dir")).let { if (it.name == "app") it.parentFile else it }
        val allowed = listOf(".git", "build", ".gradle", ".kotlin", "raw")
        val offenders = ArrayList<String>()
        root.walkTopDown()
            .onEnter { it.name !in allowed }
            .filter { it.isFile }
            .filter { it.extension in setOf("kt", "kts", "xml", "md", "toml", "yml", "yaml", "html", "pro", "properties", "txt") }
            .forEach { file ->
                val text = runCatching { file.readText() }.getOrDefault("")
                if (text.contains('\u2014')) offenders.add(file.relativeTo(root).path)
            }
        assertTrue("em dash in: " + offenders.joinToString(", "), offenders.isEmpty())
    }
}
