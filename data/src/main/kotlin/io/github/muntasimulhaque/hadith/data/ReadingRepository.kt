package io.github.muntasimulhaque.hadith.data

import io.github.muntasimulhaque.hadith.core.Book
import io.github.muntasimulhaque.hadith.core.Chapter
import io.github.muntasimulhaque.hadith.core.ChapterPlace
import io.github.muntasimulhaque.hadith.core.Collection
import io.github.muntasimulhaque.hadith.core.Explanation
import io.github.muntasimulhaque.hadith.core.Hadith
import io.github.muntasimulhaque.hadith.core.Reference
import java.util.concurrent.ConcurrentHashMap

/** The reading's window, its chapters, and its books, read from the database. */
class ReadingRepository(private val query: Query) {

    fun books(collection: Collection): List<Book> =
        query.run(
            "SELECT collection_id, number, title_en, title_ar, first_sort, hadith_count FROM book " +
                "WHERE collection_id = ? ORDER BY number",
            collection.id,
        ).use { rows ->
            buildList {
                while (rows.next()) {
                    add(
                        Book(
                            Collection.fromId(rows.string(0)) ?: collection,
                            rows.int(1),
                            rows.string(2),
                            rows.string(3),
                            rows.int(4),
                            rows.int(5),
                        )
                    )
                }
            }
        }

    /** The browsing list: the chapter titles and their first narrations, not the introductions. */
    fun chapters(collection: Collection): List<Chapter> =
        query.run(
            "SELECT c.collection_id, c.book_number, c.chapter_id, c.number, c.title_en, c.title_ar, c.sort, " +
                "coalesce(h.number, '') FROM chapter c LEFT JOIN hadith h ON h.sort = c.sort " +
                "WHERE c.collection_id = ? ORDER BY c.sort",
            collection.id,
        ).use { rows ->
            buildList {
                while (rows.next()) {
                    add(
                        Chapter(
                            Collection.fromId(rows.string(0)) ?: collection,
                            rows.int(1),
                            rows.string(2),
                            rows.int(3),
                            rows.string(4),
                            rows.string(5),
                            rows.int(6),
                            rows.string(7),
                        )
                    )
                }
            }
        }

    /**
     * The chapter a page stands in, with the author's introduction.
     *
     * The page needs the introduction only on the chapter's first narration,
     * but it is read with the chapter so the reading never asks the database
     * again when the head is drawn. The browsing list above leaves the two
     * fields empty on purpose (owner decision, 1.2).
     */
    fun chapterOf(reference: Reference): Chapter? {
        val hadith = hadith(reference) ?: return null
        return query.run(
            "SELECT c.collection_id, c.book_number, c.chapter_id, c.number, c.title_en, c.title_ar, c.sort, " +
                "coalesce(h.number, ''), c.intro_en, c.intro_ar FROM chapter c " +
                "LEFT JOIN hadith h ON h.sort = c.sort " +
                "WHERE c.collection_id = ? AND c.book_number = ? AND c.chapter_id = ?",
            hadith.reference.collection.id,
            hadith.bookNumber.toString(),
            hadith.chapterId,
        ).use { rows ->
            if (!rows.next()) null else Chapter(
                Collection.fromId(rows.string(0)) ?: hadith.reference.collection,
                rows.int(1),
                rows.string(2),
                rows.int(3),
                rows.string(4),
                rows.string(5),
                rows.int(6),
                rows.string(7),
                rows.string(8),
                rows.string(9),
            )
        }
    }

    fun hadith(reference: Reference): Hadith? {
        val exact = query.run(
            "SELECT collection_id, number, sort, book_number, chapter_id, in_book_number, arabic, english, " +
                "grade_en, grade_ar FROM hadith WHERE collection_id = ? AND number = ?",
            reference.collection.id,
            reference.number,
        ).use { rows -> if (rows.next()) read(rows) else null }
        if (exact != null) return exact
        // One narration can carry several numbers. A reader who types the
        // second one lands on the row that holds them all (owner decision, 1.3).
        val canonical = aliasNumber(reference.collection, reference.number) ?: return null
        return query.run(
            "SELECT collection_id, number, sort, book_number, chapter_id, in_book_number, arabic, english, " +
                "grade_en, grade_ar FROM hadith WHERE collection_id = ? AND number = ?",
            reference.collection.id,
            canonical,
        ).use { rows -> if (rows.next()) read(rows) else null }
    }

    private fun aliasNumber(collection: Collection, alias: String): String? =
        query.run(
            "SELECT number FROM hadith_alias WHERE collection_id = ? AND alias = ?",
            collection.id,
            alias,
        ).use { rows -> if (rows.next()) rows.string(0) else null }

    /** The first narration of a book, or of a collection when [book] is null. */
    fun firstOf(collection: Collection, book: Int? = null): Hadith? =
        query.run(
            "SELECT collection_id, number, sort, book_number, chapter_id, in_book_number, arabic, english, " +
                "grade_en, grade_ar FROM hadith WHERE collection_id = ?" +
                (if (book != null) " AND book_number = ?" else "") + " ORDER BY sort LIMIT 1",
            collection.id,
            *(if (book != null) arrayOf(book.toString()) else emptyArray()),
        ).use { rows -> if (rows.next()) read(rows) else null }

    fun hadithAt(sort: Int): Hadith? =
        query.run(
            "SELECT collection_id, number, sort, book_number, chapter_id, in_book_number, arabic, english, " +
                "grade_en, grade_ar FROM hadith WHERE sort = ?",
            sort.toString(),
        ).use { rows -> if (rows.next()) read(rows) else null }

    private val bookCache = ConcurrentHashMap<Collection, Map<Int, Book>>()

    private fun booksOf(collection: Collection): Map<Int, Book> =
        bookCache.getOrPut(collection) { books(collection).associateBy { it.number } }

    /** The book a hadith stands in. */
    fun bookOf(hadith: Hadith): Book? = booksOf(hadith.reference.collection)[hadith.bookNumber]

    /** HadeethEnc's explanation, when the optional layer covers this page. */
    fun explanation(hadith: Hadith): Explanation? =
        query.run(
            "SELECT explanation_en, benefits_en, grade_en, takhrij_en, sources_en, link, version " +
                "FROM explanation WHERE sort = ?",
            hadith.sort.toString(),
        ).use { rows ->
            if (!rows.next()) null else Explanation(
                text = rows.string(0),
                benefits = rows.string(1),
                grade = rows.string(2),
                takhrij = rows.string(3),
                sources = rows.string(4),
                link = rows.string(5),
                version = rows.string(6),
            )
        }

    /**
     * A collection's size, from the book table's own counts. Counting the
     * hadith table scans fifty megabytes of text on the first frame and
     * measured 2.4 seconds on the owner's emulator; the books already carry
     * the number, and the content gate checks it (owner decision, 0.6).
     */
    fun count(collection: Collection): Int =
        query.run(
            "SELECT coalesce(SUM(hadith_count), 0) FROM book WHERE collection_id = ?",
            collection.id,
        ).use { rows -> if (rows.next()) rows.int(0) else 0 }

    /** The sort of the collection's first narration, from its first book. */
    fun firstSort(collection: Collection): Int? =
        query.run(
            "SELECT MIN(first_sort) FROM book WHERE collection_id = ?",
            collection.id,
        ).use { rows -> if (rows.next()) rows.int(0) else null }

    private fun read(rows: Rows): Hadith = Hadith(
        reference = Reference(
            Collection.fromId(rows.string(0)) ?: Collection.Bukhari,
            rows.string(1),
        ),
        sort = rows.int(2),
        bookNumber = rows.int(3),
        chapterId = rows.string(4),
        inBookNumber = rows.int(5),
        arabic = rows.string(6),
        english = rows.string(7),
        gradeEn = rows.string(8),
        gradeAr = rows.string(9),
    )
}
