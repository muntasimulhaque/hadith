package io.github.muntasimulhaque.hadith.tools

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File

/**
 * The development database's source: the two public JSON sets, for the owner's
 * machine only, while Sunnah.com's API key is awaited.
 *
 * Sahih al-Bukhari comes from fawazahmed0/hadith-api (public domain, complete,
 * in Sunnah.com's numbering) with its chapter titles from
 * meeAtif/hadith_datasets, whose Reference field carries Sunnah.com's number.
 * Sahih Muslim comes whole from the second set. Neither set carries grades, so
 * every narration is graded Sahih, which is what the two books are. This
 * database is stamped dev and checkdb refuses it for a release build (owner
 * decision, 0.1).
 */
class DevSources(private val raw: File) {

    private val json = Json { ignoreUnknownKeys = true }

    fun read(): ContentSet {
        val bukhariArabic = objectAt(File(raw, "ara-bukhari.min.json"))
        val bukhariEnglish = objectAt(File(raw, "eng-bukhari.min.json"))
        val muslimEnglish = objectAt(File(raw, "eng-muslim.min.json"))
        val muslim = arrayAt(File(raw, "hf-muslim.json"))
        val bukhariChapterRows = arrayAt(File(raw, "hf-bukhari.json"))

        val collections = listOf(
            SourceCollection("bukhari", "Sahih al-Bukhari", "صحيح البخاري", "Muhsin Khan"),
            SourceCollection("muslim", "Sahih Muslim", "صحيح مسلم", "Abdul Hamid Siddiqui"),
        )

        val chapters = ArrayList<SourceChapter>()
        val hadiths = ArrayList<SourceHadith>()
        val books = ArrayList<SourceBook>()

        // Bukhari: the text and the numbering from the first set, the chapter
        // titles from the second by base number.
        val chapterTitles = HashMap<Int, Pair<String, String>>()
        for (row in bukhariChapterRows) {
            val first = row.jsonObject
            val reference = first.text("Reference")
            val number = reference.substringAfterLast(':').takeWhile { it.isDigit() }.toIntOrNull() ?: continue
            chapterTitles[number] = Pair(first.text("Chapter_Title_Arabic"), first.text("Chapter_Title_English"))
        }
        val arabicByNumber = HashMap<String, String>()
        for (row in bukhariArabic["hadiths"]!!.jsonArray) {
            val item = row.jsonObject
            val number = numberFrom(item["hadithnumber"]!!.jsonPrimitive.content.toDouble())
            arabicByNumber[number] = item.text("text")
        }
        val bukhariSections = sections(bukhariEnglish)
        var bukhariSequence = 0
        val bukhariChapterIds = HashMap<Pair<Int, String>, String>()
        val bukhariCounts = HashMap<Int, Int>()
        var lastBukhariTitle = Pair("", "")
        for (row in bukhariEnglish["hadiths"]!!.jsonArray) {
            val item = row.jsonObject
            val english = item.text("text").trim()
            val number = numberFrom(item["hadithnumber"]!!.jsonPrimitive.content.toDouble())
            val arabic = arabicByNumber[number].orEmpty().trim()
            if (arabic.isEmpty() && english.isEmpty()) continue
            // The development set leaves 306 Bukhari narrations with no book
            // number; book 1 is their home here, and the audit says so.
            val book = item["reference"]!!.jsonObject["book"]!!.jsonPrimitive.int.let { if (it == 0) 1 else it }
            val base = number.takeWhile { it.isDigit() }.toIntOrNull() ?: continue
            val title = chapterTitles[base] ?: lastBukhariTitle
            if (title.first.isNotEmpty()) lastBukhariTitle = title
            val chapterId = bukhariChapterIds.getOrPut(book to title.first) {
                bukhariSequence++
                val id = book.toString() + "-" + bukhariSequence
                chapters.add(
                    SourceChapter(
                        "bukhari",
                        book,
                        id,
                        bukhariSequence,
                        title.second.ifEmpty { bukhariSections[book] ?: "Book " + book },
                        title.first.ifEmpty { bukhariSections[book] ?: "Book " + book },
                    )
                )
                id
            }
            val inBook = (bukhariCounts[book] ?: 0) + 1
            bukhariCounts[book] = inBook
            hadiths.add(SourceHadith("bukhari", number, inBook - 1, book, chapterId, arabic, english, "Sahih", "صحيح", null))
        }
        for ((number, title) in bukhariSections.entries.sortedBy { it.key }) {
            if (number == 0) continue
            if ((bukhariCounts[number] ?: 0) == 0) continue
            books.add(SourceBook("bukhari", number, title, title))
        }

        // Muslim: whole from the second set, which carries its chapter titles.
        val muslimSections = sections(muslimEnglish)
        var muslimSequence = 0
        val muslimChapterIds = HashMap<Pair<Int, String>, String>()
        val muslimCounts = HashMap<Int, Int>()
        var lastMuslimTitle = Pair("", "")
        for (row in muslim) {
            val item = row.jsonObject
            val number = item.text("Reference").substringAfterLast(':')
            if (number.isEmpty()) continue
            val book = item["Chapter_Number"]!!.jsonPrimitive.int
            val titleAr = item.text("Chapter_Title_Arabic")
            val titleEn = item.text("Chapter_Title_English")
            if (titleAr.isNotEmpty()) lastMuslimTitle = Pair(titleAr, titleEn)
            val chapterId = muslimChapterIds.getOrPut(book to lastMuslimTitle.first) {
                muslimSequence++
                val id = book.toString() + "-" + muslimSequence
                chapters.add(
                    SourceChapter(
                        "muslim",
                        book,
                        id,
                        muslimSequence,
                        lastMuslimTitle.second.ifEmpty { muslimSections[book] ?: "Book " + book },
                        lastMuslimTitle.first.ifEmpty { muslimSections[book] ?: "Book " + book },
                    )
                )
                id
            }
            val arabic = item.text("Arabic_Text").trim()
            val english = item.text("English_Text").trim()
            if (arabic.isEmpty()) continue
            val inBook = (muslimCounts[book] ?: 0) + 1
            muslimCounts[book] = inBook
            hadiths.add(SourceHadith("muslim", number, inBook - 1, book, chapterId, arabic, english, "Sahih", "صحيح", null))
        }
        for ((number, title) in muslimSections.entries.sortedBy { it.key }) {
            if ((muslimCounts[number] ?: 0) == 0) continue
            books.add(SourceBook("muslim", number, title, title))
        }
        return ContentSet("development", collections, books, chapters, hadiths)
    }

    private fun objectAt(file: File) = json.parseToJsonElement(file.readText()).jsonObject

    private fun arrayAt(file: File) = json.parseToJsonElement(file.readText()).jsonArray

    private fun sections(root: JsonObject): Map<Int, String> =
        root["metadata"]!!.jsonObject["sections"]!!.jsonObject.entries
            .mapNotNull { (key, value) -> key.toIntOrNull()?.let { it to value.jsonPrimitive.content } }
            .toMap()

    private fun JsonObject.text(key: String): String = this[key]?.jsonPrimitive?.content.orEmpty()
}
