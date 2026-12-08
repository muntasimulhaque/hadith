package io.github.muntasimulhaque.hadith.tools

import io.github.muntasimulhaque.hadith.core.Collection
import io.github.muntasimulhaque.hadith.core.Hadith
import io.github.muntasimulhaque.hadith.core.MatchFinder
import io.github.muntasimulhaque.hadith.core.Normalize
import io.github.muntasimulhaque.hadith.core.Ranking
import io.github.muntasimulhaque.hadith.core.Reference
import io.github.muntasimulhaque.hadith.core.SearchQuery

/**
 * The search, run against the built database.
 *
 * The index filters by one script's terms at a time (the Arabic index removes
 * diacritics, the English keeps every mark), so a mixed query intersects the
 * two sets here, and the order is [Ranking]'s. The search gate and the app run
 * the same three statements (owner decision, 0.1).
 */
class Search(private val db: Sqlite) {

    data class Hit(val hadith: Hadith, val chapterTitleEn: String, val chapterTitleAr: String, val score: Int)

    fun text(query: SearchQuery.Text, collection: Collection? = null, limit: Int = 500): List<Hit> {
        val arabic = SearchQuery.arabicTerms(query.terms)
        val latin = SearchQuery.latinTerms(query.terms)
        val sets = ArrayList<Set<Int>>()
        if (arabic.isNotEmpty()) sets.add(match("fts_ar", SearchQuery.matchOf(arabic)))
        if (latin.isNotEmpty()) sets.add(match("fts_en", SearchQuery.matchOf(latin)))
        val rowids: Set<Int> = when {
            sets.isEmpty() -> emptySet()
            sets.size == 1 -> sets.first()
            else -> sets.reduce { a, b -> a intersect b }
        }
        val chapterSorts = if (arabic.isEmpty() || latin.isEmpty()) {
            chapters(SearchQuery.matchOf(query.terms))
        } else {
            chapters(SearchQuery.matchOf(query.terms))
        }
        val candidates = LinkedHashSet<Int>(rowids)
        candidates.addAll(chapterSorts)
        val hits = ArrayList<Hit>()
        for (sort in candidates) {
            val hadith = hadith(sort) ?: continue
            if (collection != null && hadith.reference.collection != collection) continue
            val titles = titles(hadith)
            hits.add(Hit(hadith, titles.first, titles.second, Ranking.score(query.terms, hadith.arabic, hadith.english, titles.first)))
        }
        return hits.sortedWith(compareByDescending<Hit> { it.score }.thenBy { it.hadith.sort }).take(limit)
    }

    /** The hadith a number jump lands on, in each book that has it. */
    fun jump(base: Int, suffix: String): List<Hadith> =
        listOf(Collection.Bukhari, Collection.Muslim).mapNotNull { collection ->
            val exact = hadith(collection.id, base.toString() + suffix)
            exact ?: firstWithBase(collection.id, base)
        }

    /**
     * The hadith a reference names: the exact number, or the first narration
     * that carries it when the source prints it with a letter (muslim 8 is
     * 8a on the page).
     */
    fun exists(reference: Reference): Hadith? =
        hadith(reference.collection.id, reference.number)
            ?: firstWithBase(reference.collection.id, reference.baseNumber)

    private fun match(table: String, expression: String): Set<Int> {
        if (expression.isEmpty()) return emptySet()
        val ids = LinkedHashSet<Int>()
        db.prepare("SELECT rowid FROM $table WHERE $table MATCH ? LIMIT 4000").use { statement ->
            statement.setString(1, expression)
            statement.executeQuery().use { rows ->
                while (rows.next()) ids.add(rows.getInt(1))
            }
        }
        return ids
    }

    /** The first hadith of every chapter whose title matches. */
    private fun chapters(expression: String): Set<Int> {
        if (expression.isEmpty()) return emptySet()
        val ids = LinkedHashSet<Int>()
        db.prepare("SELECT rowid FROM fts_ch WHERE fts_ch MATCH ? LIMIT 400").use { statement ->
            statement.setString(1, expression)
            statement.executeQuery().use { rows ->
                while (rows.next()) {
                    val rowid = rows.getInt(1)
                    db.prepare(
                        "SELECT MIN(h.sort) FROM chapter c JOIN hadith h " +
                            "ON h.collection_id = c.collection_id AND h.book_number = c.book_number " +
                            "AND h.chapter_id = c.chapter_id WHERE c.rowid = ?"
                    ).use { inner ->
                        inner.setInt(1, rowid)
                        inner.executeQuery().use { found ->
                            if (found.next()) {
                                val sort = found.getInt(1)
                                if (!found.wasNull()) ids.add(sort)
                            }
                        }
                    }
                }
            }
        }
        return ids
    }

    private fun hadith(sort: Int): Hadith? {
        db.prepare(
            "SELECT collection_id, number, sort, book_number, chapter_id, in_book_number, arabic, english, grade_en, grade_ar " +
                "FROM hadith WHERE sort = ?"
        ).use { statement ->
            statement.setInt(1, sort)
            statement.executeQuery().use { rows ->
                if (!rows.next()) return null
                return read(rows)
            }
        }
    }

    private fun hadith(collection: String, number: String): Hadith? {
        db.prepare(
            "SELECT collection_id, number, sort, book_number, chapter_id, in_book_number, arabic, english, grade_en, grade_ar " +
                "FROM hadith WHERE collection_id = ? AND number = ?"
        ).use { statement ->
            statement.setString(1, collection)
            statement.setString(2, number)
            statement.executeQuery().use { rows ->
                if (!rows.next()) return null
                return read(rows)
            }
        }
    }

    private fun firstWithBase(collection: String, base: Int): Hadith? {
        db.prepare(
            "SELECT collection_id, number, sort, book_number, chapter_id, in_book_number, arabic, english, grade_en, grade_ar " +
                "FROM hadith WHERE collection_id = ? AND base_number = ? ORDER BY suffix LIMIT 1"
        ).use { statement ->
            statement.setString(1, collection)
            statement.setInt(2, base)
            statement.executeQuery().use { rows ->
                if (!rows.next()) return null
                return read(rows)
            }
        }
    }

    private fun read(rows: java.sql.ResultSet): Hadith = Hadith(
        reference = Reference(
            Collection.fromId(rows.getString(1)) ?: Collection.Bukhari,
            rows.getString(2),
        ),
        sort = rows.getInt(3),
        bookNumber = rows.getInt(4),
        chapterId = rows.getString(5),
        inBookNumber = rows.getInt(6),
        arabic = rows.getString(7),
        english = rows.getString(8),
        gradeEn = rows.getString(9),
        gradeAr = rows.getString(10),
    )

    private fun titles(hadith: Hadith): Pair<String, String> {
        db.prepare("SELECT title_en, title_ar FROM chapter WHERE collection_id = ? AND book_number = ? AND chapter_id = ?").use { statement ->
            statement.setString(1, hadith.reference.collection.id)
            statement.setInt(2, hadith.bookNumber)
            statement.setString(3, hadith.chapterId)
            statement.executeQuery().use { rows ->
                if (rows.next()) return Pair(rows.getString(1), rows.getString(2))
            }
        }
        return Pair("", "")
    }

    fun ranges(text: String, terms: List<SearchQuery.Term>): List<IntRange> = MatchFinder.ranges(text, terms)
}
