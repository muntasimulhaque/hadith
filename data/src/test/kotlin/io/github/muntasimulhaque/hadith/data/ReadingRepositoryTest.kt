package io.github.muntasimulhaque.hadith.data

import io.github.muntasimulhaque.hadith.core.Collection
import io.github.muntasimulhaque.hadith.core.Reference
import io.github.muntasimulhaque.hadith.core.bareArabic
import io.github.muntasimulhaque.hadith.core.bareEnglish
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
    fun `the book counts are the collection's counts`() {
        val connection = openContent()
        assumeTrue(connection != null)
        connection!!.use {
            val reading = ReadingRepository(JdbcQuery(it))
            for (collection in Collection.entries) {
                val actual = JdbcQuery(it)
                    .run("SELECT COUNT(*) FROM hadith WHERE collection_id = ?", collection.id)
                    .use { rows -> if (rows.next()) rows.int(0) else 0 }
                assertEquals(actual, reading.count(collection))
                val first = JdbcQuery(it)
                    .run("SELECT MIN(sort) FROM hadith WHERE collection_id = ?", collection.id)
                    .use { rows -> if (rows.next()) rows.int(0) else 0 }
                assertEquals(first, reading.firstSort(collection))
            }
        }
    }

    @Test
    fun `the page index is the sort minus the collection's first sort`() {
        val connection = openContent()
        assumeTrue(connection != null)
        connection!!.use {
            val reading = ReadingRepository(JdbcQuery(it))
            for (collection in Collection.entries) {
                val first = reading.firstOf(collection) ?: continue
                val count = reading.count(collection)
                var checked = 0
                // Every page of the pager is a primary key lookup, and its
                // index names the same narration the count promised.
                var index = 0
                while (index < count) {
                    val hadith = reading.hadithAt(first.sort + index)
                    assertNotNull("page " + index + " of " + collection.id, hadith)
                    assertEquals(collection, hadith!!.reference.collection)
                    assertEquals(first.sort + index, hadith.sort)
                    index += 97
                    checked++
                }
                assertTrue(checked > 0)
                println(collection.id + ": " + count + " pages, " + checked + " checked")
            }
        }
    }

    @Test
    fun `a chapter names the hadith it begins at`() {
        val connection = openContent()
        assumeTrue(connection != null)
        connection!!.use {
            assumeTrue(!it.isFixtureDatabase())
            val reading = ReadingRepository(JdbcQuery(it))
            val chapters = reading.chapters(Collection.Bukhari)
            assertTrue(chapters.isNotEmpty())
            for (chapter in chapters) {
                val hadith = reading.hadithAt(chapter.sort)
                assertNotNull("chapter " + chapter.chapterId + " begins nowhere", hadith)
                assertEquals(chapter.firstNumber, hadith!!.reference.number)
            }
            println("chapters with a first narration: " + chapters.size)
        }
    }

    @Test
    fun `a combined number opens the narration that carries it`() {
        val connection = openContent()
        assumeTrue(connection != null)
        connection!!.use {
            assumeTrue(!it.isFixtureDatabase())
            val reading = ReadingRepository(JdbcQuery(it))
            val hadith = reading.hadith(Reference(Collection.Bukhari, "300"))
            assertNotNull(hadith)
            assertEquals("299, 300, 301", hadith!!.reference.number)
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
