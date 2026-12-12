package io.github.muntasimulhaque.hadith.tools

import java.io.File
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/** Builds content/hadith.db, its manifest, and its audit from one source. */
object Build {

    enum class Mode { Api, Fixture, Dev }

    fun run(root: File, mode: Mode, version: String? = null): Int {
        var set = when (mode) {
            Mode.Fixture -> Fixture.read()
            Mode.Dev -> DevSources(File(root, "content/raw/dev")).read()
            Mode.Api -> ApiSources(File(root, "content/raw/sunnah")).read()
        }
        if (set.hadiths.isEmpty()) {
            println("the source has no hadith: " + set.source)
            return 1
        }
        if (mode == Mode.Api) {
            val (explanationVersion, _) = Explanations.meta(root)
            val explanations = Explanations.read(root)
            if (explanations.isNotEmpty()) {
                set = set.copy(explanations = explanations, explanationVersion = explanationVersion)
                println("explanations: " + explanations.size + " rows, version " + explanationVersion)
            }
        }
        val now = Instant.now().atZone(ZoneOffset.UTC)
        val contentVersion = version?.takeIf { it.isNotBlank() }
            ?: (DateTimeFormatter.ofPattern("yyyy.MM.dd").format(now) + ".1")
        val builtAt = DateTimeFormatter.ISO_INSTANT.format(now.toInstant())
        val sourceDir = when (mode) {
            Mode.Api -> File(root, "content/raw/sunnah")
            Mode.Dev -> File(root, "content/raw/dev")
            Mode.Fixture -> null
        }
        // The read date is the source's, not the rebuild's. A build from a
        // cached response keeps the date that response was read, so a content
        // fix does not claim a newer reading than the one that happened
        // (owner decision, 0.8).
        val readAt = sourceDir?.let { File(it, "read-at.txt") }
            ?.takeIf { it.isFile }
            ?.readText()
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: builtAt
        val fixture = when (mode) {
            Mode.Fixture -> "true"
            Mode.Dev -> "dev"
            Mode.Api -> "false"
        }
        val stats = Db.write(File(root, "content/hadith.db"), set, contentVersion, fixture, builtAt)
        Manifest.write(root, contentVersion, fixture, readAt)
        println(
            "built content/hadith.db (" + stats.bytes + " bytes): bukhari " + stats.bukhari +
                ", muslim " + stats.muslim + ", source " + set.source + ", fixture " + fixture
        )
        return if (stats.bytes > SIZE_LIMIT) {
            println("the database is over the line: " + stats.bytes + " bytes, the line is " + SIZE_LIMIT)
            0
        } else {
            0
        }
    }

    /** The plan's line for a database that ships inside the app. */
    const val SIZE_LIMIT = 60_000_000L
}
