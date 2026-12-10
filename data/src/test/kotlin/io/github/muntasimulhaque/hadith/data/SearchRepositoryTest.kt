package io.github.muntasimulhaque.hadith.data

import io.github.muntasimulhaque.hadith.core.Collection
import io.github.muntasimulhaque.hadith.core.Hadith
import io.github.muntasimulhaque.hadith.core.Ranking
import io.github.muntasimulhaque.hadith.core.Reference
import io.github.muntasimulhaque.hadith.core.SearchQuery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

class SearchRepositoryTest {

    /** Every hadith with its chapter titles, loaded once for the oracle scan. */
    private fun loadAll(query: Query): Map<Int, Triple<Hadith, String, String>> {
        val all = HashMap<Int, Triple<Hadith, String, String>>()
        query.run(
            "SELECT h.collection_id, h.number, h.sort, h.book_number, h.chapter_id, h.in_book_number, h.arabic, h.english, " +
                "h.grade_en, h.grade_ar, coalesce(c.title_en, ''), coalesce(c.title_ar, '') " +
                "FROM hadith h LEFT JOIN chapter c ON c.collection_id = h.collection_id " +
                "AND c.book_number = h.book_number AND c.chapter_id = h.chapter_id",
        ).use { rows ->
            while (rows.next()) {
                val hadith = Hadith(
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
                all[hadith.sort] = Triple(hadith, rows.string(10), rows.string(11))
            }
        }
        return all
    }

    /**
     * The full scan the app no longer runs: every candidate the index names,
     * scored by [Ranking]. The two-pass search must agree with it on its
     * first page, or the shortlist is hiding a result the gate would find.
     */
    private fun fullScan(query: Query, text: String, all: Map<Int, Triple<Hadith, String, String>>): List<Reference> {
        val parsed = SearchQuery.parse(text) as SearchQuery.Text
        val arabic = SearchQuery.arabicTerms(parsed.terms)
        val latin = SearchQuery.latinTerms(parsed.terms)
        fun rowsOf(table: String, expression: String): Set<Int> {
            val ids = HashSet<Int>()
            query.run("SELECT rowid FROM $table WHERE $table MATCH ?", expression).use { rows ->
                while (rows.next()) ids.add(rows.int(0))
            }
            return ids
        }
        val candidates = HashSet<Int>()
        if (arabic.isNotEmpty() && latin.isNotEmpty()) {
            candidates.addAll(rowsOf("fts_ar", SearchQuery.matchOf(arabic)).intersect(rowsOf("fts_en", SearchQuery.matchOf(latin))))
        } else if (arabic.isNotEmpty()) {
            candidates.addAll(rowsOf("fts_ar", SearchQuery.matchOf(arabic)))
        } else if (latin.isNotEmpty()) {
            candidates.addAll(rowsOf("fts_en", SearchQuery.matchOf(latin)))
        }
        query.run(
            "SELECT h.sort FROM fts_ch JOIN chapter c ON c.rowid = fts_ch.rowid " +
                "JOIN hadith h ON h.collection_id = c.collection_id AND h.book_number = c.book_number " +
                "AND h.chapter_id = c.chapter_id WHERE fts_ch MATCH ?",
            SearchQuery.matchOf(parsed.terms),
        ).use { rows -> while (rows.next()) candidates.add(rows.int(0)) }

        return candidates.mapNotNull { sort ->
            val (hadith, titleEn, titleAr) = all[sort] ?: return@mapNotNull null
            val score = Ranking.score(parsed.terms, hadith.arabic, hadith.english, titleEn + " " + titleAr)
            hadith.reference to score
        }.sortedWith(compareByDescending<Pair<Reference, Int>> { it.second }.thenBy { it.first.toString() })
            .map { it.first }
    }

    @Test
    fun `the first page agrees with a full scan's`() {
        val connection = openContent()
        assumeTrue(connection != null)
        connection!!.use {
            val query = JdbcQuery(it)
            val search = SearchRepository(query)
            val all = loadAll(query)
            for (text in listOf("intentions", "صلاة", "prayer patience", "allah")) {
                val parsed = SearchQuery.parse(text) as SearchQuery.Text
                val started = System.nanoTime()
                val actual = search.search(parsed, null, limit = 100).map { it.reference }
                val millis = (System.nanoTime() - started) / 1_000_000
                val expected = fullScan(query, text, all)
                println(text + ": two-pass " + millis + " ms, " + actual.size + " results, full scan " + expected.size)
                assertEquals("first page for " + text, expected.take(50), actual.take(50))
            }
        }
    }

    @Test
    fun `the article is not a wall`() {
        val connection = openContent()
        assumeTrue(connection != null)
        connection!!.use {
            val search = SearchRepository(JdbcQuery(it))
            val bare = search.search(SearchQuery.parse("صلاة") as SearchQuery.Text, null, limit = 100).map { it.reference }.toSet()
            val withArticle = search.search(SearchQuery.parse("الصلاة") as SearchQuery.Text, null, limit = 100).map { it.reference }.toSet()
            println("صلاة results=" + bare.size + " الصلاة results=" + withArticle.size + " shared=" + bare.intersect(withArticle).size)
            // The same word either way: the two queries differ only in the
            // order of their OR group, so the pages agree on any database.
            assertEquals(bare, withArticle)
            if (!it.isFixtureDatabase()) assertTrue(bare.size >= 50)
        }
    }

    @Test
    fun `a chapter title brings its first hadith`() {
        val connection = openContent()
        assumeTrue(connection != null)
        connection!!.use {
            val search = SearchRepository(JdbcQuery(it))
            val results = search.search(SearchQuery.parse("Revelation") as SearchQuery.Text, null, limit = 100)
            assertTrue(results.take(20).any { it.reference.collection == Collection.Bukhari })
            assertTrue(results.take(20).any { search.hadith(it.reference)?.bookNumber == 1 })
        }
    }

    @Test
    fun `a number jump lands on the lettered narration`() {
        val connection = openContent()
        assumeTrue(connection != null)
        connection!!.use {
            val search = SearchRepository(JdbcQuery(it))
            val jumps = search.jump(8, "")
            println("jump 8: " + jumps.map { it.reference })
            assertTrue(jumps.any { it.reference == Reference(Collection.Muslim, "8a") })
            assertTrue(jumps.any { it.reference == Reference(Collection.Bukhari, "8") })
        }
    }
    @Test
    fun `a quoted phrase is ranked and washed`() {
        val connection = openContent()
        assumeTrue(connection != null)
        connection!!.use {
            val search = SearchRepository(JdbcQuery(it))
            val parsed = SearchQuery.parse("\"reward of deeds\"") as SearchQuery.Text
            val results = search.search(parsed, null, limit = 100)
            val first = results.firstOrNull { it.reference == Reference(Collection.Bukhari, "1") }
            assertTrue("the first hadith should carry the phrase", first != null)
            assertTrue("the phrase should be washed", first?.englishRanges?.isNotEmpty() == true)
        }
    }
}
