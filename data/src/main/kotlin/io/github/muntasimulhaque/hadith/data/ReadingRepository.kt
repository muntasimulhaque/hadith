package io.github.muntasimulhaque.hadith.data

import android.database.Cursor
import io.github.muntasimulhaque.hadith.core.Book
import io.github.muntasimulhaque.hadith.core.Chapter
import io.github.muntasimulhaque.hadith.core.Collection
import io.github.muntasimulhaque.hadith.core.Hadith
import io.github.muntasimulhaque.hadith.core.Reference
import io.github.muntasimulhaque.hadith.core.ReadingItem

/** The reading's window, its chapters, and its books, read from the database. */
class ReadingRepository(private val database: ContentDatabase) {

    private fun cursor(sql: String, vararg args: String): Cursor = database.query(sql, *args)

    fun books(collection: Collection): List<Book> =
        cursor(
            "SELECT collection_id, number, title_en, title_ar, first_sort, hadith_count FROM book " +
                "WHERE collection_id = ? ORDER BY number",
            collection.id,
        ).use { rows ->
            buildList {
                while (rows.moveToNext()) {
                    add(
                        Book(
                            Collection.fromId(rows.getString(0)) ?: collection,
                            rows.getInt(1),
                            rows.getString(2),
                            rows.getString(3),
                            rows.getInt(4),
                            rows.getInt(5),
                        )
                    )
                }
            }
        }

    fun chapters(collection: Collection): List<Chapter> =
        cursor(
            "SELECT collection_id, book_number, chapter_id, number, title_en, title_ar, sort FROM chapter " +
                "WHERE collection_id = ? ORDER BY sort",
            collection.id,
        ).use { rows ->
            buildList {
                while (rows.moveToNext()) {
                    add(
                        Chapter(
                            Collection.fromId(rows.getString(0)) ?: collection,
                            rows.getInt(1),
                            rows.getString(2),
                            rows.getInt(3),
                            rows.getString(4),
                            rows.getString(5),
                            rows.getInt(6),
                        )
                    )
                }
            }
        }

    fun chapterOf(reference: Reference): Chapter? {
        val hadith = hadith(reference) ?: return null
        return cursor(
            "SELECT collection_id, book_number, chapter_id, number, title_en, title_ar, sort FROM chapter " +
                "WHERE collection_id = ? AND book_number = ? AND chapter_id = ?",
            hadith.reference.collection.id,
            hadith.bookNumber.toString(),
            hadith.chapterId,
        ).use { rows ->
            if (!rows.moveToNext()) null else Chapter(
                Collection.fromId(rows.getString(0)) ?: hadith.reference.collection,
                rows.getInt(1),
                rows.getString(2),
                rows.getInt(3),
                rows.getString(4),
                rows.getString(5),
                rows.getInt(6),
            )
        }
    }

    fun hadith(reference: Reference): Hadith? =
        cursor(
            "SELECT collection_id, number, sort, book_number, chapter_id, in_book_number, arabic, english, " +
                "grade_en, grade_ar FROM hadith WHERE collection_id = ? AND number = ?",
            reference.collection.id,
            reference.number,
        ).use { rows -> if (rows.moveToNext()) read(rows) else null }

    /** The first narration of a book, or of a collection when [book] is null. */
    fun firstOf(collection: Collection, book: Int? = null): Hadith? =
        cursor(
            "SELECT collection_id, number, sort, book_number, chapter_id, in_book_number, arabic, english, " +
                "grade_en, grade_ar FROM hadith WHERE collection_id = ?" +
                (if (book != null) " AND book_number = ?" else "") + " ORDER BY sort LIMIT 1",
            collection.id,
            *(if (book != null) arrayOf(book.toString()) else emptyArray()),
        ).use { rows -> if (rows.moveToNext()) read(rows) else null }

    fun hadithAt(sort: Int): Hadith? =
        cursor(
            "SELECT collection_id, number, sort, book_number, chapter_id, in_book_number, arabic, english, " +
                "grade_en, grade_ar FROM hadith WHERE sort = ?",
            sort.toString(),
        ).use { rows -> if (rows.moveToNext()) read(rows) else null }

    /**
     * A window of the reading, its chapter heads in place.
     *
     * [fromSort] is where the window starts; [count] is how many narrations it
     * carries. The heading of the chapter the window opens inside is drawn
     * first, so the reader always knows where they stand (owner decision, 0.1).
     */
    fun window(collection: Collection, fromSort: Int?, count: Int): List<ReadingItem> {
        val items = ArrayList<ReadingItem>()
        val hadiths = ArrayList<Hadith>()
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
        cursor(sql.toString(), *args.toTypedArray()).use { rows ->
            while (rows.moveToNext()) hadiths.add(read(rows))
        }
        if (hadiths.isEmpty()) return items
        val titles = HashMap<String, Chapter>()
        for (chapter in chapters(collection)) titles[chapter.bookNumber.toString() + "/" + chapter.chapterId] = chapter
        var lastChapter = ""
        for (hadith in hadiths) {
            val key = hadith.bookNumber.toString() + "/" + hadith.chapterId
            if (key != lastChapter) {
                lastChapter = key
                titles[key]?.let { items.add(ReadingItem.Heading(it)) }
            }
            items.add(ReadingItem.Entry(hadith))
        }
        return items
    }

    fun count(collection: Collection): Int =
        cursor("SELECT COUNT(*) FROM hadith WHERE collection_id = ?", collection.id).use { rows ->
            if (rows.moveToNext()) rows.getInt(0) else 0
        }

    private fun read(rows: Cursor): Hadith = Hadith(
        reference = Reference(
            Collection.fromId(rows.getString(0)) ?: Collection.Bukhari,
            rows.getString(1),
        ),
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
