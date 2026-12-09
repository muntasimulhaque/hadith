package io.github.muntasimulhaque.hadith.data

import io.github.muntasimulhaque.hadith.core.Book
import io.github.muntasimulhaque.hadith.core.Chapter
import io.github.muntasimulhaque.hadith.core.ChapterPlace
import io.github.muntasimulhaque.hadith.core.Collection
import io.github.muntasimulhaque.hadith.core.Hadith
import io.github.muntasimulhaque.hadith.core.Reference
import io.github.muntasimulhaque.hadith.core.ReadingItem
import io.github.muntasimulhaque.hadith.core.place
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

    fun chapters(collection: Collection): List<Chapter> =
        query.run(
            "SELECT collection_id, book_number, chapter_id, number, title_en, title_ar, sort FROM chapter " +
                "WHERE collection_id = ? ORDER BY sort",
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
                        )
                    )
                }
            }
        }

    fun chapterOf(reference: Reference): Chapter? {
        val hadith = hadith(reference) ?: return null
        return query.run(
            "SELECT collection_id, book_number, chapter_id, number, title_en, title_ar, sort FROM chapter " +
                "WHERE collection_id = ? AND book_number = ? AND chapter_id = ?",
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
            )
        }
    }

    fun hadith(reference: Reference): Hadith? =
        query.run(
            "SELECT collection_id, number, sort, book_number, chapter_id, in_book_number, arabic, english, " +
                "grade_en, grade_ar FROM hadith WHERE collection_id = ? AND number = ?",
            reference.collection.id,
            reference.number,
        ).use { rows -> if (rows.next()) read(rows) else null }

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

    /**
     * A window of the reading: a book's head where the book begins (and at the
     * head of the window, so the reader knows the book), a chapter's head where
     * the chapter begins or resumes, and the narrations between. The heads are
     * read once per collection and kept for the life of the process, because the
     * database is read only (owner decision, 0.3).
     */
    fun window(collection: Collection, fromSort: Int?, count: Int): List<ReadingItem> {
        val sql = StringBuilder(
            "SELECT collection_id, number, sort, book_number, chapter_id, in_book_number, arabic, english, " +
                "grade_en, grade_ar FROM hadith WHERE collection_id = ?"
        )
        val args = ArrayList<String>()
        args.add(collection.id)
        if (fromSort != null) {
            sql.append(" AND sort >= ?")
            args.add(fromSort.toString())
        }
        sql.append(" ORDER BY sort LIMIT ").append(count)
        val hadiths = ArrayList<Hadith>()
        query.run(sql.toString(), *args.toTypedArray()).use { rows ->
            while (rows.next()) hadiths.add(read(rows))
        }
        if (hadiths.isEmpty()) return emptyList()
        val chapters = chapterTitles(collection)
        val books = booksOf(collection)
        val items = ArrayList<ReadingItem>()
        var lastBook = -1
        var lastPlace: ChapterPlace? = null
        for (hadith in hadiths) {
            if (hadith.bookNumber != lastBook) {
                lastBook = hadith.bookNumber
                books[hadith.bookNumber]?.let { items.add(ReadingItem.BookHead(it, hadith.sort)) }
            }
            val place = hadith.place
            if (place != lastPlace) {
                lastPlace = place
                chapters[place]?.let { items.add(ReadingItem.Heading(it, hadith.sort)) }
            }
            items.add(ReadingItem.Entry(hadith))
        }
        return items
    }

    private val chapterCache = ConcurrentHashMap<Collection, Map<ChapterPlace, Chapter>>()
    private val bookCache = ConcurrentHashMap<Collection, Map<Int, Book>>()

    private fun chapterTitles(collection: Collection): Map<ChapterPlace, Chapter> =
        chapterCache.getOrPut(collection) { chapters(collection).associateBy { it.place } }

    private fun booksOf(collection: Collection): Map<Int, Book> =
        bookCache.getOrPut(collection) { books(collection).associateBy { it.number } }

    /** The book a hadith stands in. */
    fun bookOf(hadith: Hadith): Book? = booksOf(hadith.reference.collection)[hadith.bookNumber]

    fun count(collection: Collection): Int =
        query.run("SELECT COUNT(*) FROM hadith WHERE collection_id = ?", collection.id).use { rows ->
            if (rows.next()) rows.int(0) else 0
        }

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
