package io.github.muntasimulhaque.hadith

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Every string in English has its Bangla twin, except the names and the bare
 * formats marked translatable="false" (AGENTS.md, Style).
 */
class CopyParityTest {

    @Test
    fun `every english string has a bangla twin, and the frozen ones stand alone`() {
        val root = File(System.getProperty("user.dir")).let { if (it.name == "app") it.parentFile else it }
        val modules = listOf("app", "ui", "feature-reading", "feature-search", "feature-browse", "feature-settings")
        for (module in modules) {
            val english = File(root, module + "/src/main/res/values/strings.xml")
            val bangla = File(root, module + "/src/main/res/values-bn/strings.xml")
            if (!english.isFile) continue
            val englishKeys = keys(english.readText())
            val banglaKeys = if (bangla.isFile) keys(bangla.readText()) else emptyMap()
            for ((key, frozen) in englishKeys) {
                if (frozen) continue
                assertTrue(module + ": " + key + " has no Bangla twin", banglaKeys.containsKey(key))
            }
            for (key in banglaKeys.keys) {
                assertTrue(module + ": " + key + " is Bangla only", englishKeys.containsKey(key))
            }
        }
    }

    private fun keys(xml: String): Map<String, Boolean> {
        val out = LinkedHashMap<String, Boolean>()
        for (match in Regex("<string\\s+([^>]*)>").findAll(xml)) {
            val attributes = match.groupValues[1]
            val name = Regex("name=\"([^\"]+)\"").find(attributes)?.groupValues?.get(1) ?: continue
            out[name] = attributes.contains("translatable=\"false\"")
        }
        return out
    }
}
