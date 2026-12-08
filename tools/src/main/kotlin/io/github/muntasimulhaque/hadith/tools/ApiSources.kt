package io.github.muntasimulhaque.hadith.tools

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File

/**
 * Sunnah.com's API responses, read from content/raw/sunnah, cached by fetch.
 *
 * The shape is the API's own: a hadith carries per-language bodies and its
 * book and chapter, and a chapter carries per-language titles. The Arabic
 * body's HTML is turned into paragraphs and its text kept verbatim, the
 * Prophet glyph included (owner decision, 0.1).
 */
class ApiSources(private val raw: File) {

    private val json = Json { ignoreUnknownKeys = true }

    fun read(): ContentSet {
        val collections = ArrayList<SourceCollection>()
        val books = ArrayList<SourceBook>()
        val chapters = ArrayList<SourceChapter>()
        val hadiths = ArrayList<SourceHadith>()
        val translators = mapOf("bukhari" to "Muhsin Khan", "muslim" to "Abdul Hamid Siddiqui")
        for (name in listOf("bukhari", "muslim")) {
            val collection = json.parseToJsonElement(File(raw, "collection-" + name + ".json").readText()).jsonObject
            val languages = collection["collection"]?.jsonArray ?: JsonArray(emptyList())
            collections.add(
                SourceCollection(
                    name,
                    languages.firstOrNull { it.jsonObject["lang"]?.jsonPrimitive?.content == "en" }
                        ?.jsonObject?.get("title")?.jsonPrimitive?.content ?: name,
                    languages.firstOrNull { it.jsonObject["lang"]?.jsonPrimitive?.content == "ar" }
                        ?.jsonObject?.get("title")?.jsonPrimitive?.content ?: name,
                    translators[name] ?: "",
                )
            )
            val bookRows = json.parseToJsonElement(File(raw, "books-" + name + ".json").readText()).jsonObject["data"]!!.jsonArray
            for (row in bookRows) {
                val book = row.jsonObject
                val number = book["bookNumber"]!!.jsonPrimitive.content.toIntOrNull() ?: continue
                val titles = book["book"]?.jsonArray ?: JsonArray(emptyList())
                books.add(
                    SourceBook(
                        name,
                        number,
                        titles.firstOrNull { it.jsonObject["lang"]?.jsonPrimitive?.content == "en" }
                            ?.jsonObject?.get("name")?.jsonPrimitive?.content ?: "Book " + number,
                        titles.firstOrNull { it.jsonObject["lang"]?.jsonPrimitive?.content == "ar" }
                            ?.jsonObject?.get("name")?.jsonPrimitive?.content ?: "Book " + number,
                    )
                )
                val chapterFile = File(raw, "chapters-" + name + "-" + number + ".json")
                if (chapterFile.isFile) {
                    val rows = json.parseToJsonElement(chapterFile.readText()).jsonObject["data"]?.jsonArray ?: JsonArray(emptyList())
                    for (chapterRow in rows) {
                        val chapter = chapterRow.jsonObject
                        val id = chapter["chapterId"]!!.jsonPrimitive.content
                        val titlesOfChapter = chapter["chapter"]?.jsonArray ?: JsonArray(emptyList())
                        chapters.add(
                            SourceChapter(
                                name,
                                number,
                                id,
                                number,
                                titlesOfChapter.firstOrNull { it.jsonObject["lang"]?.jsonPrimitive?.content == "en" }
                                    ?.jsonObject?.get("chapterTitle")?.jsonPrimitive?.content ?: "",
                                titlesOfChapter.firstOrNull { it.jsonObject["lang"]?.jsonPrimitive?.content == "ar" }
                                    ?.jsonObject?.get("chapterTitle")?.jsonPrimitive?.content ?: "",
                            )
                        )
                    }
                }
                val hadithFile = File(raw, "hadiths-" + name + "-" + number + ".json")
                if (!hadithFile.isFile) continue
                val rows = json.parseToJsonElement(hadithFile.readText()).jsonObject["data"]?.jsonArray ?: JsonArray(emptyList())
                for (hadithRow in rows) {
                    val hadith = hadithRow.jsonObject
                    val numberText = hadith["hadithNumber"]!!.jsonPrimitive.content
                    val chapterId = hadith["chapterId"]?.jsonPrimitive?.content ?: ""
                    val languages = hadith["hadith"]?.jsonArray ?: JsonArray(emptyList())
                    val english = languages.firstOrNull { it.jsonObject["lang"]?.jsonPrimitive?.content == "en" }
                    val arabic = languages.firstOrNull { it.jsonObject["lang"]?.jsonPrimitive?.content == "ar" }
                    val grades = english?.jsonObject?.get("grades")?.jsonArray ?: JsonArray(emptyList())
                    val gradeEn = grades.firstOrNull()?.jsonObject?.get("grade")?.jsonPrimitive?.content
                    val gradeAr = arabic?.jsonObject?.get("grades")?.jsonArray?.firstOrNull()
                        ?.jsonObject?.get("grade")?.jsonPrimitive?.content
                    val gradedBy = grades.firstOrNull()?.jsonObject?.get("graded_by")?.jsonPrimitive?.content
                    hadiths.add(
                        SourceHadith(
                            name,
                            numberText,
                            number,
                            chapterId,
                            paragraphs(arabic?.jsonObject?.get("body")?.jsonPrimitive?.content.orEmpty()),
                            paragraphs(english?.jsonObject?.get("body")?.jsonPrimitive?.content.orEmpty()),
                            gradeEn,
                            gradeAr,
                            gradedBy,
                        )
                    )
                }
            }
        }
        return ContentSet("Sunnah.com API v1", collections, books, chapters, hadiths)
    }

    /**
     * The API's body is HTML made of p elements: every element becomes a
     * paragraph on its own line, the tags go, the entities are decoded, and
     * the words, the Prophet glyph included, are kept exactly.
     */
    fun paragraphs(html: String): String {
        val marked = html.replace(Regex("(?i)</p>\\s*<p[^>]*>"), "\n")
            .replace(Regex("(?i)<br\\s*/?>"), "\n")
        val text = marked.replace(Regex("(?s)<[^>]*>"), "")
        val decoded = text
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
        return decoded.split('\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
    }
}
