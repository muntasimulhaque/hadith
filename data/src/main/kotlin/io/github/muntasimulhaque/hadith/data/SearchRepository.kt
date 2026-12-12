package io.github.muntasimulhaque.hadith.data

import io.github.muntasimulhaque.hadith.core.Collection
import io.github.muntasimulhaque.hadith.core.Hadith
import io.github.muntasimulhaque.hadith.core.MatchFinder
import io.github.muntasimulhaque.hadith.core.MatchInfo
import io.github.muntasimulhaque.hadith.core.Ranking
import io.github.muntasimulhaque.hadith.core.Reference
import io.github.muntasimulhaque.hadith.core.SearchQuery

/**
 * The search in two passes. The index counts every hit with matchinfo, in C,
 * over every row it matched, and nothing is loaded but a number per row; the
 * [PREFILTER] heaviest rows plus every chapter the title matched are then read
 * in one statement and ordered by [Ranking], which is the same function the
 * search gate runs, so the first page is the gate's (owner decision, 0.3).
 *
 * The Arabic and the English are one index each, so a query in both scripts
 * intersects them here. Nothing is interpolated into SQL: every value is a
 * bound argument (owner decision, 0.1).
 */
class SearchRepository(private val query: Query) {

    fun search(
        query: SearchQuery.Text,
        collection: Collection?,
        limit: Int = 100,
    ): List<SearchHit> {
        val arabic = SearchQuery.arabicTerms(query.terms)
        val latin = SearchQuery.latinTerms(query.terms)
        val arabicWeights = if (arabic.isEmpty()) emptyMap() else weigh("fts_ar", SearchQuery.matchOf(arabic))
        val latinWeights = if (latin.isEmpty()) emptyMap() else weigh("fts_en", SearchQuery.matchOf(latin))
        val rowWeights: Map<Int, Int> = when {
            arabicWeights.isEmpty() -> latinWeights
            latinWeights.isEmpty() -> arabicWeights
            else -> {
                val small = if (arabicWeights.size < latinWeights.size) arabicWeights else latinWeights
                val large = if (small === arabicWeights) latinWeights else arabicWeights
                small.mapNotNull { (sort, weight) -> large[sort]?.let { sort to (weight + it) } }.toMap()
            }
        }
        val weights = HashMap(rowWeights)
        for ((sort, chapterHits) in chapters(SearchQuery.matchOf(query.terms))) {
            weights[sort] = (weights[sort] ?: 0) + chapterHits * CHAPTER_WEIGHT
        }
        if (weights.isEmpty()) return emptyList()
        val shortlist = weights.entries
            .sortedWith(compareByDescending<Map.Entry<Int, Int>> { it.value }.thenBy { it.key })
            .take(PREFILTER)
            .map { it.key }
        val placeholders = shortlist.joinToString(",") { "?" }
        val hadiths = HashMap<Int, Hadith>()
        val titles = HashMap<Int, Pair<String, String>>()
        this.query.run(
            "SELECT h.collection_id, h.number, h.sort, h.book_number, h.chapter_id, h.in_book_number, h.arabic, h.english, " +
                "h.grade_en, h.grade_ar, coalesce(c.title_en, ''), coalesce(c.title_ar, '') FROM hadith h " +
                "LEFT JOIN chapter c ON c.collection_id = h.collection_id " +
                "AND c.book_number = h.book_number AND c.chapter_id = h.chapter_id " +
                "WHERE h.sort IN ($placeholders)",
            *shortlist.map { it.toString() }.toTypedArray(),
        ).use { rows ->
            while (rows.next()) {
                val hadith = read(rows)
                hadiths[hadith.sort] = hadith
                titles[hadith.sort] = rows.string(10) to rows.string(11)
            }
        }
        // Rank the shortlist first and cut excerpts only for the page that
        // will be read: an excerpt costs a scan of both texts, and most of
        // the shortlist is never drawn (owner decision, 0.3).
        val scored = ArrayList<Triple<Hadith, Pair<String, String>, Int>>()
        for (sort in shortlist) {
            val hadith = hadiths[sort] ?: continue
            if (collection != null && hadith.reference.collection != collection) continue
            val title = titles[sort] ?: ("" to "")
            val score = Ranking.score(
                query.terms,
                hadith.arabic,
                hadith.english,
                title.first + " " + title.second,
            )
            scored.add(Triple(hadith, title, score))
        }
        return scored
            .sortedWith(compareByDescending<Triple<Hadith, Pair<String, String>, Int>> { it.third }.thenBy { it.first.reference.toString() })
            .take(limit)
            .map { (hadith, title, score) ->
                // The page shows the words where they fell: an excerpt around the
                // first match, cut at word boundaries, not the head of a narration
                // that may run for a screen (owner decision, 0.1).
                val arabicExcerpt = excerpt(hadith.arabic, query.terms)
                val englishExcerpt = excerpt(hadith.english, query.terms)
                SearchHit(
                    hadith.reference,
                    title.first,
                    title.second,
                    arabicExcerpt.first,
                    englishExcerpt.first,
                    arabicExcerpt.second,
                    englishExcerpt.second,
                    score,
                )
            }
    }

    /** The hadith a reference names, with the lettered form when it is bare. */
    fun resolve(reference: Reference): Hadith? =
        hadith(reference) ?: firstWithBase(reference.collection.id, reference.baseNumber)

    fun jump(base: Int, suffix: String): List<Hadith> = listOf(Collection.Bukhari, Collection.Muslim).mapNotNull { collection ->
        hadith(Reference(collection, base.toString() + suffix)) ?: firstWithBase(collection.id, base)
    }

    fun hadith(reference: Reference): Hadith? {
        val exact = query.run(
            "SELECT collection_id, number, sort, book_number, chapter_id, in_book_number, arabic, english, grade_en, grade_ar " +
                "FROM hadith WHERE collection_id = ? AND number = ?",
            reference.collection.id,
            reference.number,
        ).use { rows -> if (rows.next()) read(rows) else null }
        if (exact != null) return exact
        val canonical = query.run(
            "SELECT number FROM hadith_alias WHERE collection_id = ? AND alias = ?",
            reference.collection.id,
            reference.number,
        ).use { rows -> if (rows.next()) rows.string(0) else null } ?: return null
        return query.run(
            "SELECT collection_id, number, sort, book_number, chapter_id, in_book_number, arabic, english, grade_en, grade_ar " +
                "FROM hadith WHERE collection_id = ? AND number = ?",
            reference.collection.id,
            canonical,
        ).use { rows -> if (rows.next()) read(rows) else null }
    }

    fun hadithAt(sort: Int): Hadith? =
        query.run(
            "SELECT collection_id, number, sort, book_number, chapter_id, in_book_number, arabic, english, grade_en, grade_ar " +
                "FROM hadith WHERE sort = ?",
            sort.toString(),
        ).use { rows -> if (rows.next()) read(rows) else null }

    private fun firstWithBase(collection: String, base: Int): Hadith? =
        query.run(
            "SELECT collection_id, number, sort, book_number, chapter_id, in_book_number, arabic, english, grade_en, grade_ar " +
                "FROM hadith WHERE collection_id = ? AND base_number = ? ORDER BY suffix LIMIT 1",
            collection,
            base.toString(),
        ).use { rows -> if (rows.next()) read(rows) else null }

    /** Every row the expression matched, with the sum of its hits, counted by the index itself. */
    private fun weigh(table: String, expression: String): Map<Int, Int> {
        val weights = HashMap<Int, Int>()
        query.run("SELECT rowid, matchinfo($table, 'y') FROM $table WHERE $table MATCH ?", expression).use { rows ->
            while (rows.next()) weights[rows.int(0)] = MatchInfo.hits(rows.bytes(1))
        }
        return weights
    }

    /**
     * Every hadith of every chapter whose title matched, with the title's
     * hits. Every member carries the weight, not only the chapter's first
     * hadith, because [Ranking] pays the title's hits to every narration in
     * the chapter; paying only the first hid narrations the full scan ranks
     * in its first page (owner decision, 0.3).
     */
    private fun chapters(expression: String): Map<Int, Int> {
        val weights = HashMap<Int, Int>()
        query.run(
            "SELECT h.sort, matchinfo(fts_ch, 'y') FROM fts_ch JOIN chapter c ON c.rowid = fts_ch.rowid " +
                "JOIN hadith h ON h.collection_id = c.collection_id AND h.book_number = c.book_number " +
                "AND h.chapter_id = c.chapter_id WHERE fts_ch MATCH ?",
            expression,
        ).use { rows ->
            while (rows.next()) weights[rows.int(0)] = MatchInfo.hits(rows.bytes(1))
        }
        return weights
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
        val moved = MatchFinder.ranges(window, terms)
        return window to moved
    }

    private fun read(rows: Rows): Hadith = Hadith(
        reference = Reference(Collection.fromId(rows.string(0)) ?: Collection.Bukhari, rows.string(1)),
        sort = rows.int(2),
        bookNumber = rows.int(3),
        chapterId = rows.string(4),
        inBookNumber = rows.int(5),
        arabic = rows.string(6),
        english = rows.string(7),
        gradeEn = rows.string(8),
        gradeAr = rows.string(9),
    )

    private companion object {
        /** How many of the index's heaviest rows are read and ordered. */
        const val PREFILTER = 300

        /** The weight a chapter title's hits carry, as in [Ranking]. */
        const val CHAPTER_WEIGHT = 9
    }
}
