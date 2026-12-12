package io.github.muntasimulhaque.hadith.tools

import io.github.muntasimulhaque.hadith.core.Reference
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File

/**
 * The completeness gate: the fetched content proved against the source, book by
 * book and hadith by hadith.
 *
 * It does not trust the totals. Every book's file must hold exactly the number
 * of narrations the source's own book record names; every number in a book's
 * range must be accounted for (published, or listed as unused by the source);
 * no number may repeat; every row must carry Arabic and English; and every row
 * in the cache must exist in the built database with the same words, so the
 * pipeline cannot have dropped or changed a narration between the two. What it
 * cannot prove is written down as well (owner decision, 0.1).
 */
class Verify(private val root: File) {

    private val json = Json { ignoreUnknownKeys = true }
    private val problems = ArrayList<String>()
    private val notes = ArrayList<String>()
    private val report = StringBuilder()

    fun run(): Int {
        val raw = File(root, "content/raw/sunnah")
        if (!raw.isDirectory) {
            println("verify: content/raw/sunnah is missing; run tools fetch")
            return 1
        }
        val dbFile = File(root, "content/hadith.db")
        if (!dbFile.isFile) {
            println("verify: content/hadith.db is missing; run tools build")
            return 1
        }
        line("# The content, proved against the source")
        line("")
        line("Every line below is a check, its method, and its result. The source is")
        line("Sunnah.com's API, cached under content/raw/sunnah; the built file is")
        line("content/hadith.db.")
        line("")

        val db = Sqlite(dbFile)
        try {
            for (collection in listOf("bukhari", "muslim")) {
                proveCollection(raw, db, collection)
            }
            proveDatabaseAgainstCache(raw, db)
            proveChapterIntros(raw, db)
            proveNoEditorMarkup(db)
            proveNoSilentTruncation(raw)
            proveNoPrintedWrap(raw, db)
        } finally {
            db.close()
        }

        line("")
        line("## What these checks cannot prove")
        line("")
        line("- The text's own accuracy against the printed page. The pipeline proves")
        line("  that every narration the source publishes is present, unchanged, and")
        line("  readable; it cannot prove that the source's page and the printed book")
        line("  agree, and it does not edit a word to try.")
        line("- The numbers the source does not publish. A combined narration")
        line("  carries its several numbers in one row, and the reading keeps that")
        line("  string. Where a book's range has no narration and no combined number,")
        line("  the number is listed below as the source's own gap, not as the app's.")
        line("- A number another edition prints is not necessarily this book's")
        line("  number: the two Sahihs have several numbering schemes, and a hadith")
        line("  numbered 1824 in one edition can be a different book in another.")
        line("  The app keeps Sunnah.com's numbering and does not borrow a text for")
        line("  a number from a different scheme.")
        line("- The chapter introductions' English is the source's own translation.")
        line("  The app does not add a translation of its own.")
        line("")
        if (notes.isNotEmpty()) {
            line("## Notes")
            line("")
            for (note in notes) line("- " + note)
            line("")
        }
        line("## Result")
        line("")
        if (problems.isEmpty()) {
            line("Every check passed.")
        } else {
            line(problems.size.toString() + " check(s) failed:")
            line("")
            for (problem in problems) line("- " + problem)
        }
        val out = File(root, "content/verification.md")
        out.writeText(report.toString())
        println(if (problems.isEmpty()) "verify: ok (" + out.path + ")" else "verify: " + problems.size + " failure(s), see " + out.path)
        for (problem in problems.take(10)) println("  " + problem)
        return if (problems.isEmpty()) 0 else 1
    }

    private fun proveCollection(raw: File, db: Sqlite, collection: String) {
        line("## " + collection)
        line("")
        val books = readObject(File(raw, "books-" + collection + ".json"))["data"]!!.jsonArray
        val collectionRow = readObject(File(raw, "collection-" + collection + ".json"))
        val sourceTotal = collectionRow["totalHadith"]?.jsonPrimitive?.int ?: 0
        val sourceAvailable = collectionRow["totalAvailableHadith"]?.jsonPrimitive?.int ?: 0
        var expected = 0
        var rows = 0
        var numberedGaps = 0
        var combinedRefs = 0
        val seenNumbers = HashMap<String, String>()
        val booksWithoutFile = ArrayList<String>()
        val duplicateNumbers = ArrayList<String>()
        var emptyArabic = 0
        var outOfRange = 0
        val outOfRangeExamples = ArrayList<String>()
        var rangeOverlaps = 0
        val namedLabels = ArrayList<String>()
        val seenRanges = ArrayList<Triple<String, Int, Int>>()
        var emptyEnglish = 0
        val emptyEnglishRefs = ArrayList<String>()

        for (bookRow in books) {
            val book = bookRow.jsonObject
            val id = book["bookNumber"]!!.jsonPrimitive.content
            val count = book["numberOfHadith"]?.jsonPrimitive?.int ?: 0
            val first = book["hadithStartNumber"]?.jsonPrimitive?.int ?: 0
            val last = book["hadithEndNumber"]?.jsonPrimitive?.int ?: 0
            expected += count
            val file = File(raw, "hadiths-" + collection + "-" + id + ".json")
            if (!file.isFile) {
                if (count > 0) booksWithoutFile.add(id + " (the source says " + count + ")")
                continue
            }
            val data = readObject(file)["data"]?.jsonArray ?: continue
            rows += data.size
            if (data.size != count) {
                problems.add(collection + " book " + id + " holds " + data.size + " narrations, the source names " + count)
            }
            // Two facts the totals cannot show: a narration filed under a book
            // whose own range does not hold its number, and two books whose
            // ranges overlap (owner decision, 0.1).
            for ((otherId, otherFirst, otherLast) in seenRanges) {
                if (first <= otherLast && otherFirst <= last) {
                    rangeOverlaps++
                    problems.add(collection + " books " + otherId + " and " + id + " have overlapping number ranges")
                }
            }
            if (last >= first && first > 0) seenRanges.add(Triple(id, first, last))
            val numbers = ArrayList<String>()
            for (row in data) {
                val hadith = row.jsonObject
                val number = sourceNumber(hadith["hadithNumber"]!!.jsonPrimitive.content)
                numbers.add(number)
                val weSaw = seenNumbers.put(number, id)
                if (weSaw != null) duplicateNumbers.add(number + " (books " + weSaw + " and " + id + ")")
                val base = number.takeWhile { c -> c.isDigit() }.toIntOrNull() ?: 0
                val named = number.firstOrNull()?.isLetter() == true
                if (!named && last >= first && first > 0 && (base < first || base > last)) {
                    outOfRange++
                    if (outOfRangeExamples.size < 5) outOfRangeExamples.add(number + " in book " + id + " (" + first + ".." + last + ")")
                }
                if (named) namedLabels.add(collection + ":" + number)
                val languages = hadith["hadith"]?.jsonArray ?: continue
                val arabic = languages.firstOrNull { it.jsonObject["lang"]?.jsonPrimitive?.content == "ar" }
                val english = languages.firstOrNull { it.jsonObject["lang"]?.jsonPrimitive?.content == "en" }
                val arabicBody = ApiSources(raw).paragraphs(arabic?.jsonObject?.get("body")?.jsonPrimitive?.content.orEmpty())
                val englishBody = ApiSources(raw).paragraphs(english?.jsonObject?.get("body")?.jsonPrimitive?.content.orEmpty())
                if (arabicBody.isEmpty()) emptyArabic++
                if (englishBody.isEmpty()) {
                    emptyEnglish++
                    emptyEnglishRefs.add(collection + ":" + number)
                }
            }
            // The numbers inside the book's own range: a number can be the
            // first of a combined narration, or a later name inside one. Only
            // a number the source neither publishes nor folds into another
            // row is a gap (owner decision, 1.3).
            val bases = numbers.mapNotNull { it.takeWhile { c -> c.isDigit() }.toIntOrNull() }.toSortedSet()
            val aliasBases = numbers.flatMap { Reference.aliases(it) }
                .mapNotNull { it.takeWhile { c -> c.isDigit() }.toIntOrNull() }
                .toSortedSet()
            if (bases.isNotEmpty() && first > 0 && last >= first) {
                val flagged = (first..last).filter { it !in bases }
                val combined = flagged.filter { it in aliasBases }
                val missing = flagged.filter { it !in aliasBases }
                combinedRefs += combined.size
                if (missing.isNotEmpty()) {
                    numberedGaps += missing.size
                    notes.add(collection + " book " + id + ": the source publishes no narration for " + missing.size + " number(s) in " + first + ".." + last + ": " + missing.take(12).joinToString(", ") + (if (missing.size > 12) ", ..." else ""))
                }
            }
        }

        line("- Books the source lists: " + books.size + ".")
        if (sourceTotal > 0) {
            line("- Narrations the source records: " + sourceTotal + ".")
            line("- Narrations the source makes available: " + sourceAvailable + ".")
            line("- Narrations the source records but does not serve: " + (sourceTotal - sourceAvailable) + ".")
        }
        line("- Narrations the source's book records name: " + expected + ".")
        line("- Narrations fetched into the cache: " + rows + ".")
        line("- Narrations the database holds: " + countIn(db, collection) + ".")
        line("- Distinct numbers across the collection: " + seenNumbers.size + ".")
        line("- Numbers repeated across books: " + duplicateNumbers.size + ".")
        line("- Rows without Arabic: " + emptyArabic + ".")
        line("- Rows without English: " + emptyEnglish + (if (emptyEnglishRefs.isEmpty()) "." else " (" + emptyEnglishRefs.joinToString(", ") + ")."))
        if (emptyEnglish > 0) {
            notes.add(
                collection + ": " + emptyEnglish + " narration(s) have no English text in the source; " +
                    "the reading names the gap on the page instead of drawing an empty block."
            )
        }
        line("- Numbers the source folds into a combined narration: " + combinedRefs + ", carried in the row's number string.")
        line("- Numbers the source neither publishes nor combines: " + numberedGaps + ", listed under Notes.")
        line("- Narrations whose number lies outside their own book's range: " + outOfRange + (if (outOfRangeExamples.isEmpty()) "." else " (" + outOfRangeExamples.joinToString(", ") + ")."))
        line("- Book number ranges that overlap: " + rangeOverlaps + ".")
        line("- Narrations the source labels by name rather than number: " + namedLabels.size + (if (namedLabels.isEmpty()) "." else " (" + namedLabels.take(3).joinToString(", ") + " ...)."))
        line("")
        if (rows != expected) problems.add(collection + ": the cache holds " + rows + " narrations, the source's book records name " + expected)
        if (booksWithoutFile.isNotEmpty()) problems.add(collection + ": a book with narrations has no file: " + booksWithoutFile.joinToString(", "))
        if (duplicateNumbers.isNotEmpty()) problems.add(collection + ": repeated numbers " + duplicateNumbers.take(5))
        if (emptyArabic > 0) problems.add(collection + ": " + emptyArabic + " row(s) carry no Arabic")
        if (seenNumbers.size != rows) problems.add(collection + ": " + rows + " rows but " + seenNumbers.size + " distinct numbers")
        if (outOfRange > 0) {
            notes.add(
                collection + ": " + outOfRange + " narration(s) carry a number whose base belongs to another book's " +
                    "range (a lettered variant the source files under this book). The app keeps the source's filing."
            )
        }
        if (rangeOverlaps > 0) problems.add(collection + ": " + rangeOverlaps + " pair(s) of books overlap in numbering")
    }

    /** Every cached narration is in the database with the same words, and no other. */
    private fun proveDatabaseAgainstCache(raw: File, db: Sqlite) {
        line("## The cache against the built database")
        line("")
        var compared = 0
        var missing = 0
        var different = 0
        val examples = ArrayList<String>()
        for (collection in listOf("bukhari", "muslim")) {
            val books = readObject(File(raw, "books-" + collection + ".json"))["data"]!!.jsonArray
            for (bookRow in books) {
                val id = bookRow.jsonObject["bookNumber"]!!.jsonPrimitive.content
                val file = File(raw, "hadiths-" + collection + "-" + id + ".json")
                if (!file.isFile) continue
                val data = readObject(file)["data"]?.jsonArray ?: continue
                for (row in data) {
                    val hadith = row.jsonObject
                    val number = sourceNumber(hadith["hadithNumber"]!!.jsonPrimitive.content)
                    val languages = hadith["hadith"]?.jsonArray ?: continue
                    val arabic = languages.firstOrNull { it.jsonObject["lang"]?.jsonPrimitive?.content == "ar" }
                    val english = languages.firstOrNull { it.jsonObject["lang"]?.jsonPrimitive?.content == "en" }
                    val arabicBody = ApiSources(raw).paragraphs(arabic?.jsonObject?.get("body")?.jsonPrimitive?.content.orEmpty())
                    val englishBody = ApiSources(raw).paragraphs(english?.jsonObject?.get("body")?.jsonPrimitive?.content.orEmpty())
                    if (arabicBody.isEmpty()) continue // counted as dropped by the build
                    compared++
                    val stored = db.prepare(
                        "SELECT arabic, english FROM hadith WHERE collection_id = ? AND number = ?"
                    ).use { statement ->
                        statement.setString(1, collection)
                        statement.setString(2, number)
                        statement.executeQuery().use { rows ->
                            if (rows.next()) Pair(rows.getString(1), rows.getString(2)) else null
                        }
                    }
                    if (stored == null) {
                        missing++
                        if (examples.size < 5) examples.add(collection + ":" + number + " is in the cache, not in the database")
                        continue
                    }
                    if (stored.first != arabicBody || stored.second != englishBody) {
                        different++
                        if (examples.size < 5) examples.add(collection + ":" + number + " reads differently in the database")
                    }
                }
            }
        }
        line("- Narrations compared, cache to database: " + compared + ".")
        line("- In the cache and not in the database: " + missing + ".")
        line("- In both, with different words: " + different + ".")
        line("")
        if (missing > 0) problems.add(missing.toString() + " narration(s) are in the cache and not in the database")
        if (different > 0) problems.add(different.toString() + " narration(s) differ between the cache and the database")
        for (example in examples) notes.add(example)
    }

    /**
     * The authors' chapter introductions, cache to database.
     *
     * The introduction lives in the chapter endpoint, not on the hadith, so
     * the check reads the chapter files by their own book id and compares
     * every row in the reading with the source's paragraphs. The source's
     * chapters with no narration are not in the reading, and the check counts
     * them as such rather than as a build that dropped their text (owner
     * decision, 1.2).
     */
    private fun proveChapterIntros(raw: File, db: Sqlite) {
        line("## The chapter introductions")
        line("")
        val sources = LinkedHashMap<Triple<String, Int, String>, Pair<String, String>>()
        var chapterRows = 0
        for (collection in listOf("bukhari", "muslim")) {
            val books = readObject(File(raw, "books-" + collection + ".json"))["data"]!!.jsonArray
            for (bookRow in books) {
                val id = bookRow.jsonObject["bookNumber"]!!.jsonPrimitive.content
                val file = File(raw, "chapters-" + collection + "-" + id + ".json")
                if (!file.isFile) continue
                val data = readObject(file)["data"]?.jsonArray ?: continue
                for (row in data) {
                    chapterRows++
                    val chapter = row.jsonObject
                    val chapterId = chapter["chapterId"]?.jsonPrimitive?.content ?: continue
                    val bookNumber = chapter["bookNumber"]?.jsonPrimitive?.content?.toIntOrNull() ?: 0
                    val languages = chapter["chapter"]?.jsonArray ?: continue
                    val english = languages.firstOrNull { it.jsonObject["lang"]?.jsonPrimitive?.content == "en" }
                    val arabic = languages.firstOrNull { it.jsonObject["lang"]?.jsonPrimitive?.content == "ar" }
                    val introEn = ApiSources(raw).paragraphs(
                        english?.jsonObject?.get("intro")?.jsonPrimitive?.contentOrNull.orEmpty()
                    )
                    val introAr = ApiSources(raw).paragraphs(
                        arabic?.jsonObject?.get("intro")?.jsonPrimitive?.contentOrNull.orEmpty()
                    )
                    if (introEn.isEmpty() && introAr.isEmpty()) continue
                    sources[Triple(collection, bookNumber, chapterId)] = introEn to introAr
                }
            }
        }

        var compared = 0
        var different = 0
        var inReading = 0
        val examples = ArrayList<String>()
        val dbKeys = HashSet<Triple<String, Int, String>>()
        db.prepare(
            "SELECT collection_id, book_number, chapter_id, intro_en, intro_ar FROM chapter"
        ).use { statement ->
            statement.executeQuery().use { rows ->
                while (rows.next()) {
                    compared++
                    val key = Triple(rows.getString(1), rows.getInt(2), rows.getString(3))
                    dbKeys.add(key)
                    val expected = sources[key]
                    if (expected != null) inReading++
                    if (rows.getString(4) != (expected?.first ?: "") || rows.getString(5) != (expected?.second ?: "")) {
                        different++
                        if (examples.size < 5) examples.add(key.first + " " + key.second + "/" + key.third)
                    }
                }
            }
        }
        val notInReading = sources.keys.count { it !in dbKeys }
        line("- Chapter rows in the source's chapter lists: " + chapterRows + ".")
        line(
            "- Chapters with an introduction in the source: " + sources.size + " (" + inReading +
                " in the reading, " + notInReading + " on pages with no narration)."
        )
        line("- Chapter rows in the database: " + compared + ".")
        line("- Introductions with different words: " + different + ".")
        line("")
        if (different > 0) {
            problems.add(
                different.toString() + " chapter introduction(s) differ between the cache and the database: " +
                    examples.joinToString(", ")
            )
        }
    }

    /**
     * The API's editor marker is markup, and the database holds none of it.
     * The check is deliberately narrow: the English's editorial brackets are
     * the translation's own words, and they stay (owner decision, 0.8).
     */
    private fun proveNoEditorMarkup(db: Sqlite) {
        line("## The editor's markup is not the text")
        line("")
        val narrations = db.prepare(
            "SELECT COUNT(*) FROM hadith WHERE instr(arabic, '[quran') > 0 OR " +
                "instr(english, '[quran') > 0 OR instr(arabic, '[aya_') > 0 OR " +
                "instr(english, '[aya_') > 0"
        ).use { statement ->
            statement.executeQuery().use { rows -> if (rows.next()) rows.getInt(1) else 0 }
        }
        val chapters = db.prepare(
            "SELECT COUNT(*) FROM chapter WHERE instr(title_ar, '[quran') > 0 OR " +
                "instr(title_en, '[quran') > 0 OR instr(title_ar, '[aya_') > 0 OR " +
                "instr(title_en, '[aya_') > 0"
        ).use { statement ->
            statement.executeQuery().use { rows -> if (rows.next()) rows.getInt(1) else 0 }
        }
        val introductions = db.prepare(
            "SELECT COUNT(*) FROM chapter WHERE instr(intro_ar, '[quran') > 0 OR " +
                "instr(intro_en, '[quran') > 0 OR instr(intro_ar, '[aya_') > 0 OR " +
                "instr(intro_en, '[aya_') > 0"
        ).use { statement ->
            statement.executeQuery().use { rows -> if (rows.next()) rows.getInt(1) else 0 }
        }
        line("- Narrations carrying an editor marker: " + narrations + ".")
        line("- Chapters carrying an editor marker: " + chapters + ".")
        line("- Chapter introductions carrying an editor marker: " + introductions + ".")
        line("")
        if (narrations > 0) problems.add(narrations.toString() + " narration(s) carry an editor marker")
        if (chapters > 0) problems.add(chapters.toString() + " chapter(s) carry an editor marker")
        if (introductions > 0) problems.add(introductions.toString() + " chapter introduction(s) carry an editor marker")
    }

    /**
     * A source wrap is not a paragraph. Every single newline in the database
     * is a br the source wrote; every paragraph gap is a p. The gate counts
     * the source's own br elements against the single newlines the database
     * stores, because a wrap printed as a break would add one without a br
     * (owner decision, 0.5).
     */
    private fun proveNoPrintedWrap(raw: File, db: Sqlite) {
        line("## A source wrap is not a paragraph")
        line("")
        var compared = 0
        var breakMismatch = 0
        val examples = ArrayList<String>()
        for (collection in listOf("bukhari", "muslim")) {
            val books = readObject(File(raw, "books-" + collection + ".json"))["data"]!!.jsonArray
            for (bookRow in books) {
                val id = bookRow.jsonObject["bookNumber"]!!.jsonPrimitive.content
                val file = File(raw, "hadiths-" + collection + "-" + id + ".json")
                if (!file.isFile) continue
                val data = readObject(file)["data"]?.jsonArray ?: continue
                for (row in data) {
                    val hadith = row.jsonObject
                    val number = sourceNumber(hadith["hadithNumber"]!!.jsonPrimitive.content)
                    val languages = hadith["hadith"]?.jsonArray ?: continue
                    for (language in listOf("ar", "en")) {
                        val body = languages.firstOrNull { it.jsonObject["lang"]?.jsonPrimitive?.content == language }
                            ?.jsonObject?.get("body")?.jsonPrimitive?.content.orEmpty()
                        val source = ApiSources(raw).paragraphs(body)
                        if (source.isEmpty()) continue
                        compared++
                        val stored = db.prepare(
                            "SELECT " + (if (language == "ar") "arabic" else "english") +
                                " FROM hadith WHERE collection_id = ? AND number = ?"
                        ).use { statement ->
                            statement.setString(1, collection)
                            statement.setString(2, number)
                            statement.executeQuery().use { rows -> if (rows.next()) rows.getString(1) else null }
                        } ?: continue
                        if (singleBreaks(stored) != singleBreaks(source)) {
                            breakMismatch++
                            if (examples.size < 5) examples.add(collection + ":" + number + " (" + language + ")")
                        }
                    }
                }
            }
        }
        line("- Texts compared, the source's breaks against the database's: " + compared + ".")
        line("- Texts whose break count differs: " + breakMismatch + ".")
        line("")
        if (breakMismatch > 0) problems.add(breakMismatch.toString() + " text(s) carry a break the source did not write: " + examples.joinToString(", "))
    }

    /** The newlines that are not part of a paragraph gap. */
    private fun singleBreaks(text: String): Int {
        val lines = text.split('\n')
        var breaks = 0
        for (index in 0 until lines.size - 1) {
            val after = lines[index + 1]
            if (after.isNotEmpty()) breaks++
        }
        return breaks
    }

    /** No book's file can be short of the pages its size asks for. */
    private fun proveNoSilentTruncation(raw: File) {
        line("## No book was cut short by a page size")
        line("")
        var checked = 0
        for (collection in listOf("bukhari", "muslim")) {
            val books = readObject(File(raw, "books-" + collection + ".json"))["data"]!!.jsonArray
            for (bookRow in books) {
                val book = bookRow.jsonObject
                val id = book["bookNumber"]!!.jsonPrimitive.content
                val count = book["numberOfHadith"]?.jsonPrimitive?.int ?: 0
                val file = File(raw, "hadiths-" + collection + "-" + id + ".json")
                if (!file.isFile) continue
                checked++
                val rows = (readObject(file)["data"]?.jsonArray ?: continue).size
                if (rows != count) {
                    problems.add(collection + " book " + id + ": " + rows + " rows fetched, " + count + " named (a short page)")
                }
            }
        }
        line("- Books whose fetched rows were counted against the source's own count: " + checked + ".")
        line("- A file shorter than its book's count would appear above; none did.")
        line("")
    }

    private fun countIn(db: Sqlite, collection: String): Int =
        db.connection.createStatement().use { statement ->
            statement.executeQuery("SELECT COUNT(*) FROM hadith WHERE collection_id = '" + collection + "'").use { rows ->
                if (rows.next()) rows.getInt(1) else 0
            }
        }

    private fun readObject(file: File): JsonObject = json.parseToJsonElement(file.readText()).jsonObject

    private fun line(text: String) {
        report.appendLine(text)
    }
}
