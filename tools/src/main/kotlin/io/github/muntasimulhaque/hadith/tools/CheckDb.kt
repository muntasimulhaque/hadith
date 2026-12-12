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
                    // The release database carries the authors' chapter
                    // introductions; a pipeline that read only the hadith
                    // endpoint would pass every other gate with none of them
                    // (owner decision, 1.2).
                    statement.executeQuery(
                        "SELECT COUNT(*) FROM chapter WHERE trim(intro_ar) <> '' OR trim(intro_en) <> ''"
                    ).use { rows ->
                        if (rows.next() && rows.getInt(1) == 0) {
                            return fail("the release database carries no chapter introductions")
                        }
                    }
                    // The source's own count is the truth: Sunnah.com reports
                    // what it has published, and the app holds every readable
                    // narration it publishes plus a count of the ones with no
                    // text (owner decision, 0.1).
                    for (id in listOf("bukhari", "muslim")) {
                        val reported = reportedAvailable(id)
                        val dropped = meta(db, "dropped_" + id)?.toIntOrNull() ?: 0
                        val held = counts[id] ?: 0
                        if (reported > 0 && held + dropped != reported) {
                            return fail(id + " holds " + held + " narrations and " + dropped + " without text, not the " + reported + " the source reports")
                        }
                        if ((bases[id] ?: 0) < 2900) return fail(id + " has only " + bases[id] + " base numbers")
                        val top = if (id == "bukhari") 7563 else 3033
                        val numbered = statement.executeQuery(
                            "SELECT COUNT(DISTINCT base_number) FROM hadith WHERE collection_id = '" + id + "' AND base_number BETWEEN 1 AND " + top
                        ).use { rows -> if (rows.next()) rows.getInt(1) else 0 }
                        if (numbered < 2900) return fail(id + " has only " + numbered + " numbered narrations")
                    }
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
                // A book's own number is its narration's place in the book,
                // dense 1..N; the reading prints it, and the daily offer's
                // threshold reads it (owner decision, 1.4).
                statement.executeQuery(
                    "SELECT collection_id, book_number, COUNT(*), MIN(in_book_number), MAX(in_book_number), COUNT(DISTINCT in_book_number) " +
                        "FROM hadith GROUP BY collection_id, book_number"
                ).use { rows ->
                    while (rows.next()) {
                        val collection = rows.getString(1)
                        val book = rows.getInt(2)
                        val count = rows.getInt(3)
                        if (rows.getInt(4) != 1 || rows.getInt(5) != count || rows.getInt(6) != count) {
                            return fail(collection + " book " + book + " has in-book numbers that are not 1 to " + count)
                        }
                    }
                }
                statement.executeQuery("SELECT COUNT(*) FROM hadith WHERE trim(arabic) = ''").use { rows ->
                    if (rows.next() && rows.getInt(1) > 0) return fail(rows.getInt(1).toString() + " hadith have no Arabic text")
                }
                // The source itself leaves one narration without an English
                // text: muslim:2525a. It is a known gap, not a silent one;
                // the reading says so on the page, and no other row may join
                // it (owner decision, 1.3).
                statement.executeQuery(
                    "SELECT COUNT(*) FROM hadith WHERE trim(english) = '' AND NOT (collection_id = 'muslim' AND number = '2525a')"
                ).use { rows ->
                    if (rows.next() && rows.getInt(1) > 0) {
                        return fail(rows.getInt(1).toString() + " hadith have no English text besides muslim:2525a")
                    }
                }
                // A combined number is one row with several names. Every name
                // in the source's string must have an alias, and every alias
                // must point at a row that exists (owner decision, 1.3).
                statement.executeQuery(
                    "SELECT COUNT(*) FROM hadith h WHERE instr(h.number, ',') > 0 AND NOT EXISTS (" +
                        "SELECT 1 FROM hadith_alias a WHERE a.collection_id = h.collection_id AND a.number = h.number)"
                ).use { rows ->
                    if (rows.next() && rows.getInt(1) > 0) return fail(rows.getInt(1).toString() + " combined numbers have no aliases")
                }
                statement.executeQuery(
                    "SELECT COUNT(*) FROM hadith_alias a WHERE NOT EXISTS (" +
                        "SELECT 1 FROM hadith h WHERE h.collection_id = a.collection_id AND h.number = a.number)"
                ).use { rows ->
                    if (rows.next() && rows.getInt(1) > 0) return fail(rows.getInt(1).toString() + " aliases point at no narration")
                }
                statement.executeQuery(
                    "SELECT COUNT(*) FROM explanation e WHERE trim(explanation_en) = '' OR NOT EXISTS (" +
                        "SELECT 1 FROM hadith h WHERE h.sort = e.sort)"
                ).use { rows ->
                    if (rows.next() && rows.getInt(1) > 0) {
                        return fail(rows.getInt(1).toString() + " explanations are empty or point at no narration")
                    }
                }
                if (fixture == "false") {
                    statement.executeQuery(
                        "SELECT COUNT(*) FROM chapter WHERE title_en = 'Book ' || book_number"
                    ).use { rows ->
                        if (rows.next() && rows.getInt(1) > 0) {
                            return fail(rows.getInt(1).toString() + " chapter(s) carry a placeholder book title")
                        }
                    }
                    statement.executeQuery(
                        "SELECT number FROM hadith_alias WHERE collection_id = 'bukhari' AND alias = '300'"
                    ).use { rows ->
                        if (!rows.next()) return fail("bukhari:300 does not resolve to its combined narration")
                    }
                }
                // The API's editor markers are markup, not the text. The
                // pipeline removes them; this gate keeps a future extractor
                // from shipping one to the reader (owner decision, 0.8).
                statement.executeQuery(
                    "SELECT COUNT(*) FROM hadith WHERE instr(arabic, '[quran') > 0 OR " +
                        "instr(english, '[quran') > 0 OR instr(arabic, '[aya_') > 0 OR " +
                        "instr(english, '[aya_') > 0"
                ).use { rows ->
                    if (rows.next() && rows.getInt(1) > 0) {
                        return fail(rows.getInt(1).toString() + " narration(s) carry an editor marker")
                    }
                }
                statement.executeQuery(
                    "SELECT COUNT(*) FROM chapter WHERE instr(title_ar, '[quran') > 0 OR " +
                        "instr(title_en, '[quran') > 0 OR instr(title_ar, '[aya_') > 0 OR " +
                        "instr(title_en, '[aya_') > 0"
                ).use { rows ->
                    if (rows.next() && rows.getInt(1) > 0) {
                        return fail(rows.getInt(1).toString() + " chapter(s) carry an editor marker")
                    }
                }
                // A title is text, and a tag in it is markup: the API wraps
                // some book names in italics, and the pipeline strips them
                // (owner decision, 0.9).
                statement.executeQuery(
                    "SELECT COUNT(*) FROM book WHERE instr(title_ar, '<') > 0 OR " +
                        "instr(title_en, '<') > 0 OR instr(title_ar, '>') > 0 OR " +
                        "instr(title_en, '>') > 0"
                ).use { rows ->
                    if (rows.next() && rows.getInt(1) > 0) {
                        return fail(rows.getInt(1).toString() + " book(s) carry markup in a title")
                    }
                }
                statement.executeQuery(
                    "SELECT COUNT(*) FROM chapter WHERE instr(title_ar, '<') > 0 OR " +
                        "instr(title_en, '<') > 0 OR instr(title_ar, '>') > 0 OR " +
                        "instr(title_en, '>') > 0"
                ).use { rows ->
                    if (rows.next() && rows.getInt(1) > 0) {
                        return fail(rows.getInt(1).toString() + " chapter(s) carry markup in a title")
                    }
                }
                // The chapter's introduction is source text too: its tags are
                // markup and its editor markers are not the text (owner
                // decision, 1.2).
                statement.executeQuery(
                    "SELECT COUNT(*) FROM chapter WHERE instr(intro_ar, '[quran') > 0 OR " +
                        "instr(intro_en, '[quran') > 0 OR instr(intro_ar, '[aya_') > 0 OR " +
                        "instr(intro_en, '[aya_') > 0"
                ).use { rows ->
                    if (rows.next() && rows.getInt(1) > 0) {
                        return fail(rows.getInt(1).toString() + " chapter(s) carry an editor marker in an introduction")
                    }
                }
                statement.executeQuery(
                    "SELECT COUNT(*) FROM chapter WHERE instr(intro_ar, '<') > 0 OR " +
                        "instr(intro_en, '<') > 0 OR instr(intro_ar, '>') > 0 OR " +
                        "instr(intro_en, '>') > 0"
                ).use { rows ->
                    if (rows.next() && rows.getInt(1) > 0) {
                        return fail(rows.getInt(1).toString() + " chapter(s) carry markup in an introduction")
                    }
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

    /** What the API's collection file says it publishes. */
    private fun reportedAvailable(id: String): Int {
        val file = File(root, "content/raw/sunnah/collection-" + id + ".json")
        if (!file.isFile) return 0
        val text = file.readText()
        return Regex("\"totalAvailableHadith\"\\s*:\\s*(\\d+)").find(text)?.groupValues?.get(1)?.toIntOrNull() ?: 0
    }

    private fun meta(db: Sqlite, key: String): String? =
        db.prepare("SELECT value FROM meta WHERE key = ?").use { statement ->
            statement.setString(1, key)
            statement.executeQuery().use { rows -> if (rows.next()) rows.getString(1) else null }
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
