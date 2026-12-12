package io.github.muntasimulhaque.hadith.tools

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File

/**
 * Sunnah.com's API responses, read from content/raw/sunnah, cached by fetch.
 *
 * The shape is the API's own: a hadith carries per-language bodies and its
 * book and chapter, and a chapter endpoint carries the per-language titles
 * and the author's introduction. The Arabic body's HTML is turned into
 * paragraphs and its text kept verbatim, the Prophet glyph included (owner
 * decision, 0.1). The introduction comes from the chapter endpoint, because
 * the hadith endpoint does not carry it; a build that reads only hadiths has
 * the chapter's title but not its opening (owner decision, 1.2).
 */
class ApiSources(private val raw: File) {

    private val json = Json { ignoreUnknownKeys = true }

    fun read(): ContentSet {
        val collections = ArrayList<SourceCollection>()
        val books = ArrayList<SourceBook>()
        val chapters = ArrayList<SourceChapter>()
        val chapterSeen = LinkedHashMap<String, SourceChapter>()
        val hadiths = ArrayList<SourceHadith>()
        val dropped = HashMap<String, Int>()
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
                    collection["totalHadith"]?.jsonPrimitive?.content?.toIntOrNull() ?: 0,
                    collection["totalAvailableHadith"]?.jsonPrimitive?.content?.toIntOrNull() ?: 0,
                )
            )
            val bookRows = json.parseToJsonElement(File(raw, "books-" + name + ".json").readText()).jsonObject["data"]!!.jsonArray
            for (row in bookRows) {
                val book = row.jsonObject
                // The introduction is a book with a name for an id; it stands
                // at 0, before the first numbered book (owner decision, 0.1).
                val number = book["bookNumber"]!!.jsonPrimitive.content.toIntOrNull() ?: 0
                val titles = book["book"]?.jsonArray ?: JsonArray(emptyList())
                // A book name is text too: the API wraps some of them in
                // italics, and the tags are markup, not the name (owner
                // decision, 0.9).
                val titleEn = titles.firstOrNull { it.jsonObject["lang"]?.jsonPrimitive?.content == "en" }
                    ?.jsonObject?.get("name")?.jsonPrimitive?.content.orEmpty()
                val titleAr = titles.firstOrNull { it.jsonObject["lang"]?.jsonPrimitive?.content == "ar" }
                    ?.jsonObject?.get("name")?.jsonPrimitive?.content.orEmpty()
                books.add(
                    SourceBook(
                        name,
                        number,
                        plain(titleEn).ifEmpty { "Book " + number },
                        plain(titleAr).ifEmpty { "Book " + number },
                    )
                )
                val bookId = book["bookNumber"]!!.jsonPrimitive.content
                val intros = chapterIntros(name, bookId)
                val hadithFile = File(raw, "hadiths-" + name + "-" + bookId + ".json")
                if (!hadithFile.isFile) continue
                val rows = json.parseToJsonElement(hadithFile.readText()).jsonObject["data"]?.jsonArray ?: JsonArray(emptyList())
                for ((rowIndex, hadithRow) in rows.withIndex()) {
                    val hadith = hadithRow.jsonObject
                    // The API writes a lettered narration as "8 a"; the app's
                    // reference is "muslim:8a", and its number is the one
                    // Sunnah.com prints (owner decision, 0.1).
                    // "8 a" is the lettered narration "8a"; "Introduction 8" is
                    // a name the source gives, and it keeps its shape.
                    val numberText = sourceNumber(hadith["hadithNumber"]!!.jsonPrimitive.content)
                    val chapterId = hadith["chapterId"]?.jsonPrimitive?.content ?: ""
                    val languages = hadith["hadith"]?.jsonArray ?: JsonArray(emptyList())
                    val english = languages.firstOrNull { it.jsonObject["lang"]?.jsonPrimitive?.content == "en" }
                    val arabic = languages.firstOrNull { it.jsonObject["lang"]?.jsonPrimitive?.content == "ar" }
                    val chapterEn = english?.jsonObject?.get("chapterTitle")?.jsonPrimitive?.content.orEmpty()
                    val chapterAr = arabic?.jsonObject?.get("chapterTitle")?.jsonPrimitive?.content.orEmpty()
                    // The chapter id is the source's own number inside the
                    // book: "17.01" is the first part of chapter 17, and the
                    // hadith's chapterNumber can be the part alone. The id's
                    // head is the number the reader needs (owner decision, 1.3).
                    val chapterNumber = chapterId.substringBefore('.').toIntOrNull() ?: 0
                    val chapterKey = name + "/" + number + "/" + chapterId
                    if (!chapterSeen.containsKey(chapterKey)) {
                        val intro = intros[chapterId]
                        chapterSeen[chapterKey] = SourceChapter(
                            name,
                            number,
                            chapterId,
                            chapterNumber,
                            plain(chapterEn),
                            plain(chapterAr).ifEmpty { plain(chapterEn) },
                            intro?.first.orEmpty(),
                            intro?.second.orEmpty(),
                        )
                    }
                    val grades = english?.jsonObject?.get("grades")?.jsonArray ?: JsonArray(emptyList())
                    val gradeEn = grades.firstOrNull()?.jsonObject?.get("grade")?.jsonPrimitive?.content
                    val gradeAr = arabic?.jsonObject?.get("grades")?.jsonArray?.firstOrNull()
                        ?.jsonObject?.get("grade")?.jsonPrimitive?.content
                    val gradedBy = grades.firstOrNull()?.jsonObject?.get("graded_by")?.jsonPrimitive?.content
                    val bodyAr = paragraphs(arabic?.jsonObject?.get("body")?.jsonPrimitive?.content.orEmpty())
                    if (bodyAr.isEmpty()) {
                        dropped[name] = (dropped[name] ?: 0) + 1
                        continue
                    }
                    hadiths.add(
                        SourceHadith(
                            name,
                            numberText,
                            rowIndex,
                            number,
                            chapterId,
                            bodyAr,
                            paragraphs(english?.jsonObject?.get("body")?.jsonPrimitive?.content.orEmpty()),
                            gradeEn,
                            gradeAr,
                            gradedBy,
                        )
                    )
                }
            }
        }
        chapters.addAll(chapterSeen.values)
        return ContentSet("Sunnah.com API v1", collections, books, chapters, hadiths, dropped)
    }

    /**
     * The chapter endpoint's introductions, by chapter id, for one book.
     *
     * The source's hadith rows name their chapter but do not repeat the
     * chapter's own introduction; the chapters endpoint is where the author's
     * opening lives. A chapter without an introduction is absent from the
     * map, and a chapter the endpoint does not list (the development sets)
     * keeps an empty one (owner decision, 1.2).
     */
    private fun chapterIntros(collection: String, bookId: String): Map<String, Pair<String, String>> {
        val file = File(raw, "chapters-" + collection + "-" + bookId + ".json")
        if (!file.isFile) return emptyMap()
        val rows = json.parseToJsonElement(file.readText()).jsonObject["data"]?.jsonArray ?: return emptyMap()
        val out = HashMap<String, Pair<String, String>>()
        for (row in rows) {
            val chapter = row.jsonObject
            val id = chapter["chapterId"]?.jsonPrimitive?.content ?: continue
            val languages = chapter["chapter"]?.jsonArray ?: continue
            val english = languages.firstOrNull { it.jsonObject["lang"]?.jsonPrimitive?.content == "en" }
            val arabic = languages.firstOrNull { it.jsonObject["lang"]?.jsonPrimitive?.content == "ar" }
            val introEn = paragraphs(english?.jsonObject?.get("intro")?.jsonPrimitive?.contentOrNull.orEmpty())
            val introAr = paragraphs(arabic?.jsonObject?.get("intro")?.jsonPrimitive?.contentOrNull.orEmpty())
            if (introEn.isNotEmpty() || introAr.isNotEmpty()) out[id] = introEn to introAr
        }
        return out
    }

    /**
     * The API's body is HTML made of p elements. A p is a paragraph; a br is a
     * line break inside it; a newline in the source HTML is a wrap, not a
     * break. The words, the Prophet glyph included, are kept exactly; only
     * whitespace changes. Paragraphs are joined with a blank line, because a
     * single newline is not a paragraph (owner decision, 0.5).
     *
     * The API also writes its own editor marker around a Quran verse, in
     * square brackets with the sura and the aya range. The marker is markup,
     * not the text: the verse and its source quotation marks stay, and the
     * marker is removed before the HTML tags are stripped. The removal is
     * narrow, because the English uses square brackets for editorial words
     * such as [the Prophet], and those are the translation's own text
     * (owner decision, 0.8).
     */
    fun paragraphs(html: String): String {
        if (html.isBlank()) return ""
        val blocks = Regex("(?is)<p[^>]*>(.*?)</p>").findAll(html)
            .map { it.groupValues[1] }
            .toList()
        val pieces = if (blocks.isEmpty()) listOf(html) else blocks
        return pieces.map { piece -> paragraph(piece) }
            .filter { it.isNotEmpty() }
            .joinToString("\n\n")
    }

    /**
     * A title is text too: a chapter's or a book's. The API writes some
     * chapter titles with an anchor around a Quran verse, and some book names
     * with italics (`The Book of <i>Zuhd</i> ...`), and the tags are markup,
     * not the title: the reading printed "a >" and a URL where the author
     * wrote a verse, and a book name printed its own tags. The same
     * extraction the body gets, collapsed to one line (owner decision, 0.9;
     * 0.6).
     *
     * The chapter introduction uses [paragraphs], not this: it is a body of
     * prose, and its p elements are its paragraphs (owner decision, 1.2).
     */
    fun plain(html: String): String = paragraph(html).replace('\n', ' ').trim()

    private fun paragraph(html: String): String {
        val marked = html.replace(Regex("(?i)<br\\s*/?>"), HARD_BREAK)
        val unmarked = marked.replace(Regex("(?is)\\[quran\\b[^\\]]*]"), "")
        val text = unmarked.replace(Regex("(?s)<[^>]*>"), "")
        val decoded = text
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
        return decoded
            .replace(Regex("[\\s\\u00A0]+"), " ")
            .replace(HARD_BREAK, "\n")
            .trim()
    }

    private companion object {
        /** A br survives the whitespace collapse; the source's own wraps do not. */
        const val HARD_BREAK = "\uE000"
    }
}
