package io.github.muntasimulhaque.hadith.data

import android.database.Cursor
import io.github.muntasimulhaque.hadith.core.Collection
import io.github.muntasimulhaque.hadith.core.Hadith
import io.github.muntasimulhaque.hadith.core.MatchFinder
import io.github.muntasimulhaque.hadith.core.Ranking
import io.github.muntasimulhaque.hadith.core.Reference
import io.github.muntasimulhaque.hadith.core.SearchQuery

/**
 * The search: the index filters, [Ranking] orders, [MatchFinder] finds where
 * the words fell.
 *
 * The Arabic and the English are one index each, so a query in both scripts
 * intersects them here; a Bangla translation, when one is attached, is a third
 * index read from its own database. Nothing is interpolated into SQL: every
 * value is a bound argument (owner decision, 0.1).
 */
class SearchRepository(private val database: ContentDatabase) {

    fun search(
        query: SearchQuery.Text,
        collection: Collection?,
        translation: ContentDatabase.Translation?,
        limit: Int = 100,
    ): List<SearchHit> {
        val arabic = SearchQuery.arabicTerms(query.terms)
        val latin = SearchQuery.latinTerms(query.terms)
        val bangla = SearchQuery.banglaTerms(query.terms)
        val sets = ArrayList<Set<Int>>()
        if (arabic.isNotEmpty()) sets.add(match("fts_ar", SearchQuery.matchOf(arabic)))
        if (latin.isNotEmpty()) sets.add(match("fts_en", SearchQuery.matchOf(latin)))
        val rowids: Set<Int> = when {
            sets.isEmpty() -> emptySet()
            sets.size == 1 -> sets.first()
            else -> sets.reduce { a, b -> a intersect b }
        }
        val candidates = LinkedHashSet<Int>(rowids)
        candidates.addAll(chapters(SearchQuery.matchOf(query.terms)))
        if (bangla.isNotEmpty() && translation?.attached != null) {
            candidates.addAll(banglaRefs(translation, SearchQuery.matchOf(bangla)))
        }
        val hits = ArrayList<SearchHit>()
        for (sort in candidates) {
            val hadith = hadithAt(sort) ?: continue
            if (collection != null && hadith.reference.collection != collection) continue
            val titles = titles(hadith)
            val banglaText = if (translation?.attached != null) banglaText(translation, hadith.reference) else null
            val score = Ranking.score(
                query.terms,
                hadith.arabic,
                hadith.english + " " + (banglaText ?: ""),
                titles.first + " " + titles.second,
            )
            // The page shows the words where they fell: an excerpt around the
            // first match, cut at word boundaries, not the head of a narration
            // that may run for a screen (owner decision, 0.1).
            val arabicExcerpt = excerpt(hadith.arabic, query.terms)
            val englishExcerpt = excerpt(hadith.english, query.terms)
            val banglaExcerpt = banglaText?.let { excerpt(it, query.terms) }
            hits.add(
                SearchHit(
                    hadith.reference,
                    titles.first,
                    titles.second,
                    arabicExcerpt.first,
                    englishExcerpt.first,
                    banglaExcerpt?.first,
                    arabicExcerpt.second,
                    englishExcerpt.second,
                    banglaExcerpt?.second ?: emptyList(),
                    score,
                )
            )
        }
        return hits.sortedWith(compareByDescending<SearchHit> { it.score }.thenBy { it.reference.toString() }).take(limit)
    }

    /** The hadith a reference names, with the lettered form when it is bare. */
    fun resolve(reference: Reference): Hadith? =
        hadith(reference) ?: firstWithBase(reference.collection.id, reference.baseNumber)

    fun jump(base: Int, suffix: String): List<Hadith> = listOf(Collection.Bukhari, Collection.Muslim).mapNotNull { collection ->
        hadith(Reference(collection, base.toString() + suffix)) ?: firstWithBase(collection.id, base)
    }

    fun hadith(reference: Reference): Hadith? {
        database.query(
            "SELECT collection_id, number, sort, book_number, chapter_id, in_book_number, arabic, english, grade_en, grade_ar " +
                "FROM hadith WHERE collection_id = ? AND number = ?",
            reference.collection.id,
            reference.number,
        ).use { rows -> return if (rows.moveToNext()) read(rows) else null }
    }

    fun hadithAt(sort: Int): Hadith? {
        database.query(
            "SELECT collection_id, number, sort, book_number, chapter_id, in_book_number, arabic, english, grade_en, grade_ar " +
                "FROM hadith WHERE sort = ?",
            sort.toString(),
        ).use { rows -> return if (rows.moveToNext()) read(rows) else null }
    }

    private fun firstWithBase(collection: String, base: Int): Hadith? {
        database.query(
            "SELECT collection_id, number, sort, book_number, chapter_id, in_book_number, arabic, english, grade_en, grade_ar " +
                "FROM hadith WHERE collection_id = ? AND base_number = ? ORDER BY suffix LIMIT 1",
            collection,
            base.toString(),
        ).use { rows -> return if (rows.moveToNext()) read(rows) else null }
    }

    private fun match(table: String, expression: String): Set<Int> {
        if (expression.isEmpty()) return emptySet()
        val ids = LinkedHashSet<Int>()
        database.query("SELECT rowid FROM " + table + " WHERE " + table + " MATCH ? LIMIT 4000", expression).use { rows ->
            while (rows.moveToNext()) ids.add(rows.getInt(0))
        }
        return ids
    }

    private fun chapters(expression: String): Set<Int> {
        if (expression.isEmpty()) return emptySet()
        val ids = LinkedHashSet<Int>()
        database.query("SELECT rowid FROM fts_ch WHERE fts_ch MATCH ? LIMIT 400", expression).use { rows ->
            while (rows.moveToNext()) {
                database.query(
                    "SELECT MIN(h.sort) FROM chapter c JOIN hadith h ON h.collection_id = c.collection_id " +
                        "AND h.book_number = c.book_number AND h.chapter_id = c.chapter_id WHERE c.rowid = ?",
                    rows.getInt(0).toString(),
                ).use { found ->
                    if (found.moveToNext() && !found.isNull(0)) ids.add(found.getInt(0))
                }
            }
        }
        return ids
    }

    private fun banglaRefs(translation: ContentDatabase.Translation, expression: String): Set<Int> {
        val alias = translation.attached ?: return emptySet()
        val sorts = LinkedHashSet<Int>()
        database.query("SELECT reference FROM " + alias + ".fts_bn WHERE " + alias + ".fts_bn MATCH ? LIMIT 2000", expression).use { rows ->
            while (rows.moveToNext()) {
                val reference = Reference.parse(rows.getString(0)) ?: continue
                database.query("SELECT sort FROM hadith WHERE collection_id = ? AND number = ?", reference.collection.id, reference.number).use { found ->
                    if (found.moveToNext()) sorts.add(found.getInt(0))
                }
            }
        }
        return sorts
    }

    private fun banglaText(translation: ContentDatabase.Translation, reference: Reference): String? {
        val alias = translation.attached ?: return null
        database.query("SELECT text FROM " + alias + ".bangla WHERE reference = ?", reference.toString()).use { rows ->
            return if (rows.moveToNext()) rows.getString(0) else null
        }
    }

    /**
     * A window of the text around its first match, with the ranges moved into
     * the window. A text with no match keeps its head.
     */
    private fun excerpt(text: String, terms: List<SearchQuery.Term>): Pair<String, List<IntRange>> {
        val ranges = MatchFinder.ranges(text, terms)
        val first = ranges.firstOrNull() ?: return text.take(240) to emptyList()
        val start = (first.first - 90).coerceAtLeast(0)
        val end = (first.last + 170).coerceAtMost(text.length)
        var from = start
        var to = end
        while (from > 0 && text[from - 1].isLetterOrDigit()) from--
        while (to < text.length && text[to].isLetterOrDigit()) to++
        val window = text.substring(from, to).trim()
        val shift = from + (text.substring(from, to).length - window.length)
        val moved = MatchFinder.ranges(window, terms)
        return window to moved
    }

    private fun titles(hadith: Hadith): Pair<String, String> {
        database.query(
            "SELECT title_en, title_ar FROM chapter WHERE collection_id = ? AND book_number = ? AND chapter_id = ?",
            hadith.reference.collection.id,
            hadith.bookNumber.toString(),
            hadith.chapterId,
        ).use { rows -> return if (rows.moveToNext()) Pair(rows.getString(0), rows.getString(1)) else Pair("", "") }
    }

    private fun read(rows: Cursor): Hadith = Hadith(
        reference = Reference(Collection.fromId(rows.getString(0)) ?: Collection.Bukhari, rows.getString(1)),
        sort = rows.getInt(2),
        bookNumber = rows.getInt(3),
        chapterId = rows.getString(4),
        inBookNumber = rows.getInt(5),
        arabic = rows.getString(6),
        english = rows.getString(7),
        gradeEn = rows.getString(8),
        gradeAr = rows.getString(9),
    )
}
