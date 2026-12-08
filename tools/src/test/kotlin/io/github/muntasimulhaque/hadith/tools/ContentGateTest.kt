package io.github.muntasimulhaque.hadith.tools

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/** The fixture builds, passes the content gate, and answers the search gate. */
class ContentGateTest {

    @Test
    fun `the fixture builds and the gates read it`() {
        val root = Files.createTempDirectory("hadith-test").toFile()
        File(root, "content").mkdirs()
        val exit = Build.run(root, Build.Mode.Fixture)
        assertTrue("build exit " + exit, exit == 0)
        assertTrue(File(root, "content/hadith.db").isFile)
        assertTrue(File(root, "content/manifest.json").isFile)
        assertTrue(CheckDb(root, release = false).run() == 0)
        assertTrue(SearchCheck(root).run() == 0)
    }

    @Test
    fun `a release build refuses the fixture`() {
        val root = Files.createTempDirectory("hadith-release").toFile()
        File(root, "content").mkdirs()
        assertTrue(Build.run(root, Build.Mode.Fixture) == 0)
        assertTrue(CheckDb(root, release = true).run() == 1)
    }
}
