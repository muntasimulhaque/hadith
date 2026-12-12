package io.github.muntasimulhaque.hadith.tools

import io.github.muntasimulhaque.hadith.core.Reference
import java.io.File

/**
 * Writes content/hadith.db from one source.
 *
 * The search index is built here, on the desktop, and shipped inside the file:
 * an index of forty megabytes would cost the phone seconds on its first run,
 * and the speed gates ask for one. FTS4's external content keeps the text in
 * the hadith table alone, so nothing is stored twice. The Arabic index removes
 * the diacritics at token time (remove_diacritics=2); the English and Bangla
 * indexes keep every mark (remove_diacritics=0), because Bengali's candrabindu
 * and anusvara are part of the word (owner decision, 0.1).
 */
object Db {

    const val SCHEMA_VERSION = 3

    fun write(file: File, set: ContentSet, contentVersion: String, fixture: String, builtAt: String): Stats {
        val stats = Stats()
        Sqlite.fresh(file).use { db ->
            db.exec("PRAGMA user_version = " + SCHEMA_VERSION)
            db.exec(
                """
                CREATE TABLE meta (key TEXT PRIMARY KEY, value TEXT NOT NULL);
                CREATE TABLE collection (
                    id TEXT PRIMARY KEY,
                    title_en TEXT NOT NULL,
                    title_ar TEXT NOT NULL,
                    translator_en TEXT NOT NULL,
                    sort INTEGER NOT NULL UNIQUE
                );
                CREATE TABLE book (
                    collection_id TEXT NOT NULL REFERENCES collection(id),
                    number INTEGER NOT NULL,
                    title_en TEXT NOT NULL,
                    title_ar TEXT NOT NULL,
                    first_sort INTEGER NOT NULL,
                    hadith_count INTEGER NOT NULL,
                    PRIMARY KEY (collection_id, number)
                );
                CREATE TABLE chapter (
                    collection_id TEXT NOT NULL,
                    book_number INTEGER NOT NULL,
                    chapter_id TEXT NOT NULL,
                    number INTEGER NOT NULL,
                    title_en TEXT NOT NULL,
                    title_ar TEXT NOT NULL,
                    intro_en TEXT NOT NULL,
                    intro_ar TEXT NOT NULL,
                    sort INTEGER NOT NULL,
                    PRIMARY KEY (collection_id, book_number, chapter_id)
                );
                CREATE TABLE hadith (
                    sort INTEGER PRIMARY KEY,
                    collection_id TEXT NOT NULL REFERENCES collection(id),
                    number TEXT NOT NULL,
                    base_number INTEGER NOT NULL,
                    suffix TEXT NOT NULL,
                    book_number INTEGER NOT NULL,
                    chapter_id TEXT NOT NULL,
                    in_book_number INTEGER NOT NULL,
                    urn_en INTEGER,
                    urn_ar INTEGER,
                    arabic TEXT NOT NULL,
                    english TEXT NOT NULL,
                    grade_en TEXT,
                    grade_ar TEXT,
                    graded_by TEXT,
                    UNIQUE (collection_id, number)
                );
                CREATE TABLE hadith_alias (
                    collection_id TEXT NOT NULL,
                    alias TEXT NOT NULL,
                    number TEXT NOT NULL,
                    PRIMARY KEY (collection_id, alias)
                );
                CREATE TABLE explanation (
                    sort INTEGER PRIMARY KEY REFERENCES hadith(sort),
                    source TEXT NOT NULL,
                    version TEXT NOT NULL,
                    explanation_en TEXT NOT NULL,
                    benefits_en TEXT NOT NULL,
                    grade_en TEXT NOT NULL,
                    takhrij_en TEXT NOT NULL,
                    sources_en TEXT NOT NULL,
                    link TEXT NOT NULL
                );
                """.trimIndent()
            )

            val order = listOf("bukhari", "muslim")
            // The reading's order is the source's own: a book's narrations as
            // it lists them, lettered variants and named entries included.
            val sorted = set.hadiths.sortedWith(
                compareBy(
                    { order.indexOf(it.collection) },
                    { it.book },
                    { it.ordinal },
                )
            )

            db.transaction {
                db.prepare(
                    "INSERT INTO collection (id, title_en, title_ar, translator_en, sort) VALUES (?, ?, ?, ?, ?)"
                ).use { insert ->
                    for (id in order) {
                        val collection = set.collections.firstOrNull { it.id == id } ?: continue
                        insert.setString(1, collection.id)
                        insert.setString(2, collection.titleEn)
                        insert.setString(3, collection.titleAr)
                        insert.setString(4, collection.translator)
                        insert.setInt(5, order.indexOf(id))
                        insert.executeUpdate()
                    }
                }

                val chapterFirstSort = HashMap<String, Int>()
                val bookFirstSort = HashMap<String, Int>()
                val bookCounts = HashMap<String, Int>()
                val inBook = HashMap<String, Int>()
                db.prepare(
                    """
                    INSERT INTO hadith (sort, collection_id, number, base_number, suffix, book_number,
                        chapter_id, in_book_number, arabic, english, grade_en, grade_ar, graded_by)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """.trimIndent()
                ).use { insert ->
                    for ((sort, hadith) in sorted.withIndex()) {
                        val bookKey = hadith.collection + "/" + hadith.book
                        val position = hadith.ordinal + 1
                        inBook[bookKey] = position
                        insert.setInt(1, sort)
                        insert.setString(2, hadith.collection)
                        insert.setString(3, hadith.number)
                        insert.setInt(4, hadith.number.takeWhile { it.isDigit() }.toIntOrNull() ?: 0)
                        insert.setString(5, hadith.number.dropWhile { it.isDigit() })
                        insert.setInt(6, hadith.book)
                        insert.setString(7, hadith.chapterId)
                        insert.setInt(8, position)
                        insert.setString(9, hadith.arabic)
                        insert.setString(10, hadith.english)
                        insert.setString(11, hadith.gradeEn)
                        insert.setString(12, hadith.gradeAr)
                        insert.setString(13, hadith.gradedBy)
                        insert.executeUpdate()

                        // A chapter id is only unique inside its book: every
                        // book of Bukhari has a chapter "1.00".
                        val chapterKey = hadith.collection + "/" + hadith.book + "/" + hadith.chapterId
                        chapterFirstSort.putIfAbsent(chapterKey, sort)
                        bookFirstSort.putIfAbsent(bookKey, sort)
                        bookCounts[bookKey] = (bookCounts[bookKey] ?: 0) + 1
                        stats.count(hadith.collection)
                    }
                }

                // One narration can carry several numbers. The hadith row
                // keeps the source's whole string; this table lets a reader
                // who types any one of them land on that row (owner decision, 1.3).
                db.prepare(
                    "INSERT OR IGNORE INTO hadith_alias (collection_id, alias, number) VALUES (?, ?, ?)"
                ).use { insert ->
                    for (hadith in sorted) {
                        for (alias in Reference.aliases(hadith.number)) {
                            insert.setString(1, hadith.collection)
                            insert.setString(2, alias)
                            insert.setString(3, hadith.number)
                            insert.executeUpdate()
                        }
                    }
                }

                // A chapter whose page is only an introduction has no
                // narration: it is not in the reading, and Browse must not
                // offer a door that opens nothing (owner decision, 0.1).
                var skipped = 0
                db.prepare(
                    "INSERT INTO chapter (collection_id, book_number, chapter_id, number, title_en, title_ar, " +
                        "intro_en, intro_ar, sort) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)"
                ).use { insert ->
                    for (chapter in set.chapters) {
                        val key = chapter.collection + "/" + chapter.book + "/" + chapter.id
                        val sort = chapterFirstSort[key]
                        if (sort == null) {
                            skipped++
                            continue
                        }
                        insert.setString(1, chapter.collection)
                        insert.setInt(2, chapter.book)
                        insert.setString(3, chapter.id)
                        insert.setInt(4, chapter.number)
                        insert.setString(5, chapter.titleEn)
                        insert.setString(6, chapter.titleAr)
                        insert.setString(7, chapter.introEn)
                        insert.setString(8, chapter.introAr)
                        insert.setInt(9, sort)
                        insert.executeUpdate()
                    }
                }

                db.prepare(
                    "INSERT INTO book (collection_id, number, title_en, title_ar, first_sort, hadith_count) VALUES (?, ?, ?, ?, ?, ?)"
                ).use { insert ->
                    for (book in set.books.sortedWith(compareBy({ order.indexOf(it.collection) }, { it.number }))) {
                        val key = book.collection + "/" + book.number
                        val count = bookCounts[key] ?: continue
                        insert.setString(1, book.collection)
                        insert.setInt(2, book.number)
                        insert.setString(3, book.titleEn)
                        insert.setString(4, book.titleAr)
                        insert.setInt(5, bookFirstSort[key] ?: 0)
                        insert.setInt(6, count)
                        insert.executeUpdate()
                    }
                }

                val explanationMatched = if (set.explanations.isEmpty()) 0 else attachExplanations(db, set)

                db.prepare("INSERT INTO meta (key, value) VALUES (?, ?)").use { insert ->
                    val rows = listOf(
                        "content_version" to contentVersion,
                        "built_at" to builtAt,
                        "source" to set.source,
                        "fixture" to fixture,
                        "schema" to SCHEMA_VERSION.toString(),
                        "bukhari_total" to stats.bukhari.toString(),
                        "muslim_total" to stats.muslim.toString(),
                        "source_total_bukhari" to (set.collections.firstOrNull { it.id == "bukhari" }?.totalHadith ?: 0).toString(),
                        "source_available_bukhari" to (set.collections.firstOrNull { it.id == "bukhari" }?.availableHadith ?: 0).toString(),
                        "source_total_muslim" to (set.collections.firstOrNull { it.id == "muslim" }?.totalHadith ?: 0).toString(),
                        "source_available_muslim" to (set.collections.firstOrNull { it.id == "muslim" }?.availableHadith ?: 0).toString(),
                        "dropped_bukhari" to (set.dropped["bukhari"] ?: 0).toString(),
                        "dropped_muslim" to (set.dropped["muslim"] ?: 0).toString(),
                        "chapters_skipped" to skipped.toString(),
                        "hadeethenc_version" to set.explanationVersion,
                        "hadeethenc_rows" to set.explanations.size.toString(),
                        "hadeethenc_matched" to explanationMatched.toString(),
                        "hadeethenc_source" to "HadeethEnc.com",
                    )
                    for ((key, value) in rows) {
                        insert.setString(1, key)
                        insert.setString(2, value)
                        insert.executeUpdate()
                    }
                }
            }

            // The normalized text the index reads, written by this pipeline:
            // SQLite's diacritic table differs between builds, so the app never
            // depends on it. The reader's Arabic keeps its marks; this copy
            // does not (owner decision, 0.1).
            db.exec("CREATE TABLE search_ar (sort INTEGER PRIMARY KEY, plain TEXT NOT NULL)")
            db.exec("CREATE TABLE search_ch (rowid INTEGER PRIMARY KEY, plain_ar TEXT NOT NULL, plain_en TEXT NOT NULL)")
            db.prepare("INSERT INTO search_ar (sort, plain) VALUES (?, ?)").use { insert ->
                for ((sort, hadith) in sorted.withIndex()) {
                    insert.setInt(1, sort)
                    insert.setString(2, io.github.muntasimulhaque.hadith.core.Normalize.arabic(hadith.arabic))
                    insert.executeUpdate()
                }
            }
            db.prepare("INSERT INTO search_ch (rowid, plain_ar, plain_en) VALUES (?, ?, ?)").use { insert ->
                for (chapter in set.chapters) {
                    val row = db.prepare("SELECT rowid FROM chapter WHERE collection_id = ? AND book_number = ? AND chapter_id = ?")
                    var rowid = 0
                    row.use { find ->
                        find.setString(1, chapter.collection)
                        find.setInt(2, chapter.book)
                        find.setString(3, chapter.id)
                        find.executeQuery().use { rows -> if (rows.next()) rowid = rows.getInt(1) }
                    }
                    if (rowid == 0) continue
                    insert.setInt(1, rowid)
                    insert.setString(2, io.github.muntasimulhaque.hadith.core.Normalize.arabic(chapter.titleAr))
                    insert.setString(3, io.github.muntasimulhaque.hadith.core.Normalize.english(chapter.titleEn))
                    insert.executeUpdate()
                }
            }
            db.exec("CREATE INDEX hadith_book ON hadith(collection_id, book_number, sort)")
            db.exec("CREATE INDEX hadith_chapter ON hadith(collection_id, chapter_id, sort)")
            db.exec(
                "CREATE VIRTUAL TABLE fts_ar USING fts4(plain, content=search_ar, " +
                    "tokenize=unicode61 'remove_diacritics=0')"
            )
            db.exec(
                "CREATE VIRTUAL TABLE fts_en USING fts4(english, content=hadith, " +
                    "tokenize=unicode61 'remove_diacritics=0')"
            )
            db.exec(
                "CREATE VIRTUAL TABLE fts_ch USING fts4(plain_ar, plain_en, content=search_ch, " +
                    "tokenize=unicode61 'remove_diacritics=0')"
            )
            db.exec("INSERT INTO fts_ar(fts_ar) VALUES('rebuild')")
            db.exec("INSERT INTO fts_en(fts_en) VALUES('rebuild')")
            db.exec("INSERT INTO fts_ar(fts_ar) VALUES('optimize')")
            db.exec("INSERT INTO fts_en(fts_en) VALUES('optimize')")
            db.exec("INSERT INTO fts_ch(fts_ch) VALUES('rebuild')")
            db.exec("INSERT INTO fts_ch(fts_ch) VALUES('optimize')")
            db.exec("VACUUM")
            stats.bytes = file.length()
        }
        return stats
    }

    /**
     * Attach HadeethEnc's explanations to the narrations their own references
     * name. The explanation is a separate row, never a change to the reading.
     * A reference may cover a range, and the same hadith may be cited by more
     * than one explanation; the first one wins (owner decision, 1.3).
     */
    private fun attachExplanations(db: Sqlite, set: ContentSet): Int {
        var matched = 0
        db.prepare(
            "INSERT OR IGNORE INTO explanation (sort, source, version, explanation_en, benefits_en, " +
                "grade_en, takhrij_en, sources_en, link) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)"
        ).use { insert ->
            for (explanation in set.explanations) {
                val refs = references(explanation.reference)
                if (refs.isEmpty()) continue
                val sources = refs.joinToString("; ") { sourceLabel(it.first, it.second) }
                for ((collection, range) in refs) {
                    val sorts = ArrayList<Int>()
                    db.prepare(
                        "SELECT sort FROM hadith WHERE collection_id = ? AND base_number BETWEEN ? AND ?"
                    ).use { find ->
                        find.setString(1, collection)
                        find.setInt(2, range.first)
                        find.setInt(3, range.last)
                        find.executeQuery().use { rows ->
                            while (rows.next()) sorts.add(rows.getInt(1))
                        }
                    }
                    for (sort in sorts) {
                        insert.setInt(1, sort)
                        insert.setString(2, "HadeethEnc.com")
                        insert.setString(3, set.explanationVersion)
                        insert.setString(4, explanation.explanationEn)
                        insert.setString(5, explanation.benefitsEn)
                        insert.setString(6, explanation.gradeEn)
                        insert.setString(7, explanation.takhrijEn)
                        insert.setString(8, sources)
                        insert.setString(9, explanation.link)
                        matched += insert.executeUpdate()
                    }
                }
            }
        }
        return matched
    }

    /** The Bukhari and Muslim numbers HadeethEnc's reference lines name. */
    private fun references(text: String): List<Pair<String, IntRange>> {
        val out = ArrayList<Pair<String, IntRange>>()
        for (line in text.lines()) {
            val collection = when {
                line.contains("صحيح البخاري") -> "bukhari"
                line.contains("صحيح مسلم") -> "muslim"
                else -> continue
            }
            val match = Regex("\\((\\d+)(?:\\s*-\\s*(\\d+))?\\)").findAll(line).lastOrNull() ?: continue
            val start = match.groupValues[1].toIntOrNull() ?: continue
            val end = match.groupValues[2].toIntOrNull() ?: start
            if (end >= start && end - start <= 100) out.add(collection to (start..end))
        }
        return out.distinct()
    }

    private fun sourceLabel(collection: String, range: IntRange): String {
        val name = if (collection == "bukhari") "Bukhari " else "Muslim "
        return name + if (range.first == range.last) {
            range.first.toString()
        } else {
            range.first.toString() + "-" + range.last.toString()
        }
    }

    class Stats {
        var bukhari = 0
        var muslim = 0
        var bytes = 0L

        fun count(collection: String) {
            when (collection) {
                "bukhari" -> bukhari++
                "muslim" -> muslim++
            }
        }
    }
}
