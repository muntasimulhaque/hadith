package io.github.muntasimulhaque.hadith.tools

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.File
import java.security.MessageDigest

/** The manifest and the audit: the record of where every byte came from. */
object Manifest {

    private const val DEV_SOURCE =
        "Development build from fawazahmed0/hadith-api (Unlicense) for Sahih al-Bukhari and " +
            "meeAtif/hadith_datasets (MIT, sourced from Sunnah.com) for Sahih Muslim and the chapter " +
            "titles; never shipped, refused by checkdb for a release build"

    /**
     * One language, English: the manifest records the license once, in the
     * language the app speaks, and carries no second one (owner decision, 0.5).
     */
    private const val LICENSE =
        "The Arabic text, the chapter titles, and the chapter introductions are the works of their " +
            "authors. The English translation of Sahih al-Bukhari is by Muhammad Muhsin Khan; of Sahih " +
            "Muslim by Abdul Hamid Siddiqui. Text and numbering are used as Sunnah.com publishes them, " +
            "with credit, in this free app; API access requested of Sunnah.com " +
            "(github.com/sunnah-com/api/issues/4664). The optional explanations are from HadeethEnc.com, " +
            "used unchanged, with their version and credit."

    class Counts(
        var hadith: Int = 0,
        var baseNumbers: Int = 0,
        var books: Int = 0,
        var chapters: Int = 0,
        var introductions: Int = 0,
        var total: Int = 0,
        var available: Int = 0,
    )

    fun write(root: File, contentVersion: String, fixture: String, readAt: String) {
        val db = File(root, "content/hadith.db")
        val sha = sha256(db)
        val counts = counts(db)
        val explanations = explanations(db)
        val manifest = buildJsonObject {
            put("contentVersion", contentVersion)
            put("source", if (fixture == "false") "Sunnah.com API v1 (https://api.sunnah.com/v1)" else DEV_SOURCE)
            put("readAt", readAt)
            put("license", LICENSE)
            put("fixture", fixture)
            put(
                "database",
                buildJsonObject {
                    put("path", "content/hadith.db")
                    put("bytes", db.length())
                    put("sha256", sha)
                }
            )
            if (explanations.isNotEmpty()) {
                put(
                    "explanations",
                    buildJsonObject {
                        put("source", explanations["source"].orEmpty())
                        put("version", explanations["version"].orEmpty())
                        put("rows", explanations["rows"]?.toIntOrNull() ?: 0)
                        put("matched", explanations["matched"]?.toIntOrNull() ?: 0)
                    }
                )
            }
            put(
                "counts",
                buildJsonObject {
                    for ((id, numbers) in counts) {
                        put(
                            id,
                            buildJsonObject {
                                put("hadith", numbers.hadith)
                                put("baseNumbers", numbers.baseNumbers)
                                put("books", numbers.books)
                                put("chapters", numbers.chapters)
                                put("introductions", numbers.introductions)
                                // What the source says it has, against what
                                // the app can carry. The difference is the
                                // source's own unfinished pages, not a
                                // narration the pipeline dropped (owner
                                // decision, 1.3).
                                if (numbers.total > 0) put("totalHadith", numbers.total)
                                if (numbers.available > 0) put("availableHadith", numbers.available)
                            }
                        )
                    }
                }
            )
        }
        File(root, "content/manifest.json")
            .writeText(Json { prettyPrint = true }.encodeToString(manifest) + System.lineSeparator())
        File(root, "content/audit-report.md").writeText(audit(fixture, readAt, sha, db.length(), counts, explanations, db))
    }

    fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(1 shl 16)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun explanations(db: File): Map<String, String> {
        Sqlite(db).use { sqlite ->
            val out = HashMap<String, String>()
            sqlite.connection.createStatement().use { statement ->
                statement.executeQuery(
                    "SELECT key, value FROM meta WHERE key LIKE 'hadeethenc_%'"
                ).use { rows ->
                    while (rows.next()) out[rows.getString(1).removePrefix("hadeethenc_")] = rows.getString(2)
                }
            }
            return out
        }
    }

    private fun counts(db: File): Map<String, Counts> {
        Sqlite(db).use { sqlite ->
            val out = LinkedHashMap<String, Counts>()
            sqlite.connection.createStatement().use { statement ->
                statement.executeQuery(
                    "SELECT collection_id, COUNT(*), COUNT(DISTINCT base_number) FROM hadith GROUP BY collection_id"
                ).use { rows ->
                    while (rows.next()) {
                        out[rows.getString(1)] = Counts(hadith = rows.getInt(2), baseNumbers = rows.getInt(3))
                    }
                }
                for ((id, counts) in out) {
                    statement.executeQuery("SELECT COUNT(*) FROM book WHERE collection_id = '" + id + "'").use { rows ->
                        if (rows.next()) counts.books = rows.getInt(1)
                    }
                    statement.executeQuery(
                        "SELECT key, value FROM meta WHERE key IN ('source_total_" + id + "', 'source_available_" + id + "')"
                    ).use { rows ->
                        while (rows.next()) {
                            when (rows.getString(1)) {
                                "source_total_" + id -> counts.total = rows.getString(2).toIntOrNull() ?: 0
                                "source_available_" + id -> counts.available = rows.getString(2).toIntOrNull() ?: 0
                            }
                        }
                    }
                    statement.executeQuery("SELECT COUNT(*) FROM chapter WHERE collection_id = '" + id + "'").use { rows ->
                        if (rows.next()) counts.chapters = rows.getInt(1)
                    }
                    statement.executeQuery(
                        "SELECT COUNT(*) FROM chapter WHERE collection_id = '" + id + "' AND " +
                            "(trim(intro_en) <> '' OR trim(intro_ar) <> '')"
                    ).use { rows ->
                        if (rows.next()) counts.introductions = rows.getInt(1)
                    }
                }
            }
            return out
        }
    }

    private fun audit(
        fixture: String,
        readAt: String,
        sha: String,
        bytes: Long,
        counts: Map<String, Counts>,
        explanations: Map<String, String>,
        db: File,
    ): String {
        val text = StringBuilder()
        text.appendLine("# The content audit")
        text.appendLine()
        text.appendLine(
            "The database was built from " +
                (if (fixture == "false") "the Sunnah.com API." else "the development sets (fixture: " + fixture + ").")
        )
        text.appendLine("The newest source response was read at " + readAt + ".")
        text.appendLine()
        text.appendLine("| Collection | Hadith | Base numbers | Books | Chapters | Introductions | Source total | Source available |")
        text.appendLine("| --- | --- | --- | --- | --- | --- | --- | --- |")
        for ((id, numbers) in counts) {
            text.appendLine(
                "| " + id + " | " + numbers.hadith + " | " + numbers.baseNumbers + " | " +
                    numbers.books + " | " + numbers.chapters + " | " + numbers.introductions + " | " +
                    numbers.total + " | " + numbers.available + " |"
            )
        }
        text.appendLine()
        for ((id, numbers) in counts) {
            if (numbers.total > 0) {
                text.appendLine(
                    "The source reports " + numbers.total + " " + id + " records and makes " +
                        numbers.available + " available; " + (numbers.total - numbers.available) +
                        " are not served."
                )
            }
        }
        text.appendLine()
        if (explanations.isNotEmpty()) {
            text.appendLine(
                "Explanations: " + (explanations["rows"] ?: "0") + " rows from " +
                    (explanations["source"] ?: "HadeethEnc.com") + " version " +
                    (explanations["version"] ?: "unknown") + "; " +
                    (explanations["matched"] ?: "0") + " matched to a narration."
            )
            text.appendLine()
        }
        Sqlite(db).use { sqlite ->
            sqlite.connection.createStatement().use { statement ->
                val suffixed = LinkedHashMap<String, Int>()
                statement.executeQuery(
                    "SELECT collection_id, COUNT(*) FROM hadith WHERE suffix <> '' GROUP BY collection_id"
                ).use { rows ->
                    while (rows.next()) suffixed[rows.getString(1)] = rows.getInt(2)
                }
                text.appendLine(
                    "Suffixed numbers: " +
                        (if (suffixed.isEmpty()) "none." else suffixed.entries.joinToString(", ") { it.key + " " + it.value } + ".")
                )
                val emptyEnglish = LinkedHashMap<String, Int>()
                statement.executeQuery(
                    "SELECT collection_id, COUNT(*) FROM hadith WHERE trim(english) = '' GROUP BY collection_id"
                ).use { rows ->
                    while (rows.next()) emptyEnglish[rows.getString(1)] = rows.getInt(2)
                }
                text.appendLine(
                    "Narrations without an English text: " +
                        (if (emptyEnglish.isEmpty()) "none." else emptyEnglish.entries.joinToString(", ") { it.key + " " + it.value } + ".")
                )
                var combinedRows = 0
                statement.executeQuery("SELECT COUNT(*) FROM hadith WHERE instr(number, ',') > 0").use { rows ->
                    if (rows.next()) combinedRows = rows.getInt(1)
                }
                var aliases = 0
                statement.executeQuery("SELECT COUNT(*) FROM hadith_alias").use { rows ->
                    if (rows.next()) aliases = rows.getInt(1)
                }
                text.appendLine("Combined-reference aliases: " + aliases + ", across " + combinedRows + " rows.")
                text.appendLine()
                text.appendLine("## Spot checks")
                text.appendLine()
                for ((collection, number) in listOf("bukhari" to "1", "bukhari" to "7563", "muslim" to "8a")) {
                    statement.executeQuery(
                        "SELECT arabic, english, book_number, in_book_number FROM hadith " +
                            "WHERE collection_id = '" + collection + "' AND number = '" + number + "'"
                    ).use { rows ->
                        if (rows.next()) {
                            text.appendLine(
                                "- " + collection + ":" + number + " is book " + rows.getInt(3) +
                                    ", hadith " + rows.getInt(4) + ". Arabic: " +
                                    rows.getString(1).take(60).replace("\n", " ") + " ... English: " +
                                    rows.getString(2).take(60).replace("\n", " ") + " ..."
                            )
                        } else {
                            text.appendLine("- " + collection + ":" + number + " is not in the database.")
                        }
                    }
                }
            }
        }
        text.appendLine()
        text.appendLine("The database is " + bytes + " bytes, SHA-256 " + sha + ".")
        return text.toString()
    }
}
