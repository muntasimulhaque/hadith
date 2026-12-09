package io.github.muntasimulhaque.hadith.data

import io.github.muntasimulhaque.hadith.core.Collection
import io.github.muntasimulhaque.hadith.core.Reference
import io.github.muntasimulhaque.hadith.core.ReadingItem
import io.github.muntasimulhaque.hadith.core.bareArabic
import io.github.muntasimulhaque.hadith.core.bareEnglish
import io.github.muntasimulhaque.hadith.core.joinWindows
import io.github.muntasimulhaque.hadith.core.key
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

class ReadingRepositoryTest {

    @Test
    fun `every reference in the database round trips through its string`() {
        val connection = openContent()
        assumeTrue(connection != null)
        connection!!.use {
            val reading = ReadingRepository(JdbcQuery(it))
            var checked = 0
            JdbcQuery(it).run("SELECT collection_id, number FROM hadith ORDER BY sort").use { rows ->
                while (rows.next()) {
                    val reference = Reference(Collection.fromId(rows.string(0))!!, rows.string(1))
                    assertEquals(reference, Reference.parse(reference.toString()))
                    checked++
                }
            }
            println("references round tripped: " + checked)
            assertTrue(checked > 0)
            if (!it.isFixtureDatabase()) assertEquals(14736, checked)
            assertNotNull(reading)
        }
    }

    @Test
    fun `every window of every book has unique keys, joined or alone`() {
        val connection = openContent()
        assumeTrue(connection != null)
        connection!!.use {
            val reading = ReadingRepository(JdbcQuery(it))
            for (collection in Collection.entries) {
                val total = reading.count(collection)
                var all: List<ReadingItem> = emptyList()
                var from = 0
                while (true) {
                    val page = reading.window(collection, from, 200)
                    assertTrue(page.isNotEmpty())
                    val pageKeys = page.map { it.key }
                    assertEquals("duplicate key in window at " + from, pageKeys.size, pageKeys.toSet().size)
                    all = joinWindows(all, page)
                    val joinedKeys = all.map { it.key }
                    assertEquals("duplicate key after join at " + from, joinedKeys.size, joinedKeys.toSet().size)
                    // Sorts are global across both books (Muslim begins at
                    // 7277), so the next window starts after this one's last
                    // narration, not a page size after zero.
                    val lastSort = page.filterIsInstance<ReadingItem.Entry>().lastOrNull()?.hadith?.sort
                    if (lastSort == null) break
                    from = lastSort + 1
                    if (page.filterIsInstance<ReadingItem.Entry>().size < 200) break
                }
                println(collection.id + ": " + total + " hadiths, " + all.size + " reading items, keys unique")
                // No two neighboring heads name the same chapter. A chapter may
                // resume after a neighbor (six do), and then it rightly has a
                // second head, separated by the chapter between.
                val adjacentRepeats = all.zipWithNext().count { (a, b) ->
                    a is ReadingItem.Heading && b is ReadingItem.Heading &&
                        a.chapter.bookNumber == b.chapter.bookNumber && a.chapter.chapterId == b.chapter.chapterId
                }
                assertEquals(0, adjacentRepeats)
            }
        }
    }

    @Test
    fun `a window opens with the head of the book it stands in`() {
        val connection = openContent()
        assumeTrue(connection != null)
        connection!!.use {
            assumeTrue(!it.isFixtureDatabase())
            val reading = ReadingRepository(JdbcQuery(it))
            val window = reading.window(Collection.Bukhari, 500, 50)
            val first = window.first()
            assertTrue(first is ReadingItem.BookHead)
            val hadith = reading.hadithAt(500)!!
            assertEquals(hadith.bookNumber, (first as ReadingItem.BookHead).book.number)
        }
    }

    @Test
    fun `a chapter is found by its book and its id`() {
        val connection = openContent()
        assumeTrue(connection != null)
        connection!!.use {
            assumeTrue(!it.isFixtureDatabase())
            val reading = ReadingRepository(JdbcQuery(it))
            val first = reading.chapterOf(Reference(Collection.Bukhari, "1"))
            assertNotNull(first)
            assertEquals(1, first!!.bookNumber)

            var number: String? = null
            JdbcQuery(it).run(
                "SELECT number FROM hadith WHERE collection_id = 'bukhari' AND book_number = 2 AND chapter_id = '2.00' LIMIT 1",
            ).use { rows -> if (rows.next()) number = rows.string(0) }
            assertNotNull(number)
            val inBook2 = reading.chapterOf(Reference(Collection.Bukhari, number!!))
            assertNotNull(inBook2)
            assertEquals(2, inBook2!!.bookNumber)
            assertEquals("2.00", inBook2.chapterId)
        }
    }

    @Test
    fun `the bare chapters are counted`() {
        val connection = openContent()
        assumeTrue(connection != null)
        connection!!.use {
            assumeTrue(!it.isFixtureDatabase())
            val reading = ReadingRepository(JdbcQuery(it))
            val bukhari = reading.chapters(Collection.Bukhari)
            val muslim = reading.chapters(Collection.Muslim)
            println(
                "bareArabic bukhari=" + bukhari.count { it.bareArabic } +
                    " muslim=" + muslim.count { it.bareArabic } +
                    "; bareEnglish bukhari=" + bukhari.count { it.bareEnglish } +
                    " muslim=" + muslim.count { it.bareEnglish },
            )
            assertEquals(90, bukhari.count { it.bareArabic } + muslim.count { it.bareArabic })
            assertEquals(67, bukhari.count { it.bareEnglish } + muslim.count { it.bareEnglish })
            assertEquals(85, bukhari.count { it.bareArabic })
            assertEquals(52, bukhari.count { it.bareEnglish })
        }
    }
}
