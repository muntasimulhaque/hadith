package io.github.muntasimulhaque.hadith.tools

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File

/**
 * The content gate.
 *
 * Every line is an assertion, and the first one that fails says its sentence
 * and exits 1. The completeness checks run only on a build from Sunnah.com's
 * API: a fixture or a development database is refused for a release build and
 * cannot pretend to be complete (owner decision, 0.1).
 */
class CheckDb(private val root: File, private val release: Boolean) {

    fun run(): Int {
        val dbFile = File(root, "content/hadith.db")
        if (!dbFile.isFile) return fail("content/hadith.db is missing; run tools build")
        val manifestFile = File(root, "content/manifest.json")
        if (!manifestFile.isFile) return fail("content/manifest.json is missing; run tools build")
        val manifest = Json.parseToJsonElement(manifestFile.readText()).jsonObject
        val fixture = manifest["fixture"]?.jsonPrimitive?.content ?: ""

        if (release && fixture != "false") {
            val kind = when (fixture) {
                "true" -> "fixture"
                "dev" -> "development"
                else -> fixture
            }
            return fail("the database is the " + kind + " build; run tools fetch and tools build for a release")
        }
        if (!listOf("false", "true", "dev").contains(fixture)) return fail("the manifest's fixture is not a known kind")

        Sqlite(dbFile).use { db ->
            db.connection.createStatement().use { statement ->
                val collections = ArrayList<String>()
                statement.executeQuery("SELECT id FROM collection ORDER BY sort").use { rows ->
                    while (rows.next()) collections.add(rows.getString(1))
                }
                if (collections != listOf("bukhari", "muslim")) {
                    return fail("the collections are " + collections + ", not bukhari and muslim")
                }

                val counts = HashMap<String, Int>()
                val bases = HashMap<String, Int>()
                statement.executeQuery(
                    "SELECT collection_id, COUNT(*), COUNT(DISTINCT base_number) FROM hadith GROUP BY collection_id"
                ).use { rows ->
                    while (rows.next()) {
                        counts[rows.getString(1)] = rows.getInt(2)
                        bases[rows.getString(1)] = rows.getInt(3)
                    }
                }
                if ((counts["bukhari"] ?: 0) == 0 || (counts["muslim"] ?: 0) == 0) {
                    return fail("a collection has no hadith: " + counts)
                }

                if (fixture == "false") {
                    if ((counts["bukhari"] ?: 0) < 7563) return fail("bukhari has " + counts["bukhari"] + " narrations, fewer than 7563")
                    if ((counts["muslim"] ?: 0) < 7300) return fail("muslim has " + counts["muslim"] + " narrations, fewer than 7300")
                    if ((bases["bukhari"] ?: 0) != 7563) return fail("bukhari has " + bases["bukhari"] + " base numbers, not 7563")
                    if ((bases["muslim"] ?: 0) != 3033) return fail("muslim has " + bases["muslim"] + " base numbers, not 3033")
                    val missingBukhari = missing(statement, "bukhari", 7563)
                    if (missingBukhari.isNotEmpty()) return fail("bukhari has no number " + missingBukhari.take(5))
                    val missingMuslim = missing(statement, "muslim", 3033)
                    if (missingMuslim.isNotEmpty()) return fail("muslim has no number " + missingMuslim.take(5))
                }

                statement.executeQuery(
                    "SELECT COUNT(*) FROM chapter c WHERE NOT EXISTS (" +
                        "SELECT 1 FROM hadith h WHERE h.collection_id = c.collection_id AND h.book_number = c.book_number AND h.chapter_id = c.chapter_id)"
                ).use { rows ->
                    if (rows.next() && rows.getInt(1) > 0) return fail(rows.getInt(1).toString() + " chapter(s) have no hadith")
                }
                statement.executeQuery(
                    "SELECT COUNT(*) FROM hadith h WHERE NOT EXISTS (" +
                        "SELECT 1 FROM chapter c WHERE c.collection_id = h.collection_id AND c.book_number = h.book_number AND c.chapter_id = h.chapter_id)"
                ).use { rows ->
                    if (rows.next() && rows.getInt(1) > 0) return fail(rows.getInt(1).toString() + " hadith are in no chapter")
                }
                statement.executeQuery(
                    "SELECT COUNT(*) FROM hadith h WHERE NOT EXISTS (" +
                        "SELECT 1 FROM book b WHERE b.collection_id = h.collection_id AND b.number = h.book_number)"
                ).use { rows ->
                    if (rows.next() && rows.getInt(1) > 0) return fail(rows.getInt(1).toString() + " hadith are in no book")
                }
                statement.executeQuery("SELECT COUNT(*), MIN(sort), MAX(sort) FROM hadith").use { rows ->
                    if (rows.next()) {
                        val total = rows.getInt(1)
                        if (rows.getInt(2) != 0 || rows.getInt(3) != total - 1) {
                            return fail("the sort is not contiguous from 0")
                        }
                    }
                }
                statement.executeQuery("SELECT COUNT(*) FROM hadith WHERE trim(arabic) = ''").use { rows ->
                    if (rows.next() && rows.getInt(1) > 0) return fail(rows.getInt(1).toString() + " hadith have no Arabic text")
                }
                statement.executeQuery("SELECT COUNT(*) FROM hadith WHERE grade_en IS NULL AND grade_ar IS NULL").use { rows ->
                    if (rows.next() && rows.getInt(1) > 0) return fail(rows.getInt(1).toString() + " hadith carry no grade at all")
                }

                // The spot checks run when the reference is present, so the
                // fixture proves the same readings the full build proves.
                for ((reference, arabic, english) in SPOTS) {
                    statement.executeQuery(
                        "SELECT arabic, english FROM hadith WHERE collection_id = '" + reference.first +
                            "' AND number = '" + reference.second + "'"
                    ).use { rows ->
                        if (rows.next()) {
                            if (!io.github.muntasimulhaque.hadith.core.Normalize.arabic(rows.getString(1)).contains(io.github.muntasimulhaque.hadith.core.Normalize.arabic(arabic))) {
                                return fail(reference.first + ":" + reference.second + " does not begin with the expected Arabic")
                            }
                            if (english.isNotEmpty() && !rows.getString(2).contains(english)) {
                                return fail(reference.first + ":" + reference.second + " does not contain the expected English")
                            }
                        }
                    }
                }
            }
        }

        val sha = Manifest.sha256(dbFile)
        val recorded = manifest["database"]?.jsonObject?.get("sha256")?.jsonPrimitive?.content
        if (recorded != sha) return fail("the manifest's checksum does not match the database")
        val bytes = manifest["database"]?.jsonObject?.get("bytes")?.jsonPrimitive?.content?.toLongOrNull()
        if (bytes != dbFile.length()) return fail("the manifest's byte count does not match the database")
        if (dbFile.length() > Build.SIZE_LIMIT) {
            println("note: the database is " + dbFile.length() + " bytes, over the " + Build.SIZE_LIMIT + " line")
        }
        println("checkdb: ok (" + dbFile.length() + " bytes, " + (if (fixture == "false") "Sunnah.com API" else fixture) + " build)")
        return 0
    }

    private fun missing(statement: java.sql.Statement, collection: String, upTo: Int): List<Int> {
        val present = HashSet<Int>()
        statement.executeQuery("SELECT base_number FROM hadith WHERE collection_id = '" + collection + "'").use { rows ->
            while (rows.next()) present.add(rows.getInt(1))
        }
        return (1..upTo).filter { it !in present }
    }

    private fun fail(message: String): Int {
        println("checkdb: " + message)
        return 1
    }

    private companion object {
        val SPOTS = listOf(
            Triple("bukhari" to "1", "حَدَّثَنَا الْحُمَيْدِيُّ", "Narrated 'Umar bin Al-Khattab"),
            Triple("bukhari" to "7563", "حَدَّثَنِي أَحْمَدُ بْنُ إِشْكَابٍ", "Narrated Abu Huraira"),
            Triple("muslim" to "8a", "حَدَّثَنِي أَبُو خَيْثَمَةَ", "Yahya b. Ya'mur"),
        )
    }
}
