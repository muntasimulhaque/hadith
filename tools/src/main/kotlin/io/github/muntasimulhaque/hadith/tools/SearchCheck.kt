package io.github.muntasimulhaque.hadith.tools

import io.github.muntasimulhaque.hadith.core.SearchQuery
import java.io.File

/**
 * The search gate: the queries the plan names, run against the built database
 * with the code the app runs. A row whose reference the database does not hold
 * is reported and skipped, so the fixture proves what it can (owner decision, 0.1).
 */
class SearchCheck(private val root: File) {

    private class Row(
        val query: String,
        val reference: String?,
        val rank: Int,
        val collectionOf: String? = null,
        val book: Int? = null,
    )

    fun run(): Int {
        val db = File(root, "content/hadith.db")
        if (!db.isFile) return fail("content/hadith.db is missing; run tools build")
        Sqlite(db).use { sqlite ->
            val search = Search(sqlite)
            var checked = 0
            var skipped = 0
            for (row in ROWS) {
                val expected = row.reference?.let { io.github.muntasimulhaque.hadith.core.Reference.parse(it) }
                if (expected != null && search.exists(expected) == null) {
                    println("skip  " + row.query + " (the database has no " + row.reference + ")")
                    skipped++
                    continue
                }
                val query = SearchQuery.parse(row.query)
                val found = when (query) {
                    is SearchQuery.NumberJump -> search.jump(query.base, query.suffix).mapIndexed { index, hadith -> index + 1 to hadith }
                    is SearchQuery.ReferenceJump -> listOfNotNull(search.exists(query.reference)?.let { 1 to it })
                    is SearchQuery.Text -> search.text(query, limit = 50).mapIndexed { index, hit -> index + 1 to hit.hadith }
                    SearchQuery.Empty -> emptyList()
                }
                val ok = when {
                    expected != null -> found.any { (rank, hadith) ->
                        hadith.reference == expected && rank <= row.rank
                    }
                    row.collectionOf != null -> found.any { (rank, hadith) ->
                        hadith.reference.collection.id == row.collectionOf &&
                            (row.book == null || hadith.bookNumber == row.book) && rank <= row.rank
                    }
                    else -> found.isNotEmpty()
                }
                if (!ok) {
                    return fail(
                        "\"" + row.query + "\" did not find " + (row.reference ?: (row.collectionOf + " book " + row.book)) +
                            " within rank " + row.rank + "; it found " +
                            found.take(5).joinToString(", ") { it.second.reference.toString() }
                    )
                }
                checked++
            }
            println("search: ok (" + checked + " checked, " + skipped + " skipped)")
            return 0
        }
    }

    private fun fail(message: String): Int {
        println("search: " + message)
        return 1
    }

    private companion object {
        val ROWS = listOf(
            // A word that many narrations carry is not a title: the canonical
            // hadith of intentions need not be first, but it must be reachable
            // in the first page of results (owner decision, 0.1).
            Row("intentions", "bukhari:1", 10),
            Row("بالنيات", "bukhari:1", 3),
            Row("\"الأعمال بالنيات\"", "bukhari:1", 1),
            // Bukhari 54's chapter title is the phrase itself, so it may stand
            // first; the canonical first hadith must still be in the first
            // three (owner decision, 0.4).
            Row("\"reward of deeds\"", "bukhari:1", 3),
            // The same narration reaches the reader as 8a, 8b, 8c, and 8d; any
            // of them is the right page, so the gate names the book.
            Row("يحيى بن يعمر", null, 10, collectionOf = "muslim", book = 1),
            Row("two words", "bukhari:7563", 5),
            // A chapter title is a phrase in the reader's head, not a unique key: the
            // first book of Bukhari must be reachable in the first ten.
            Row("Revelation", null, 10, collectionOf = "bukhari", book = 1),
            Row("bukhari 1", "bukhari:1", 1),
            Row("muslim 8", "muslim:8a", 1),
        )
    }
}
