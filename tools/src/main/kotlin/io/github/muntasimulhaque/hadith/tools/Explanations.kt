package io.github.muntasimulhaque.hadith.tools

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipFile

/**
 * HadeethEnc's English explanations, fetched once and cached beside the
 * Sunnah.com responses.
 *
 * HadeethEnc publishes a versioned workbook of selected hadiths with an
 * explanation, benefits, grade, and takhrij. The workbook has no source
 * numbers, so every row's own API card is read for its `reference`: the
 * Arabic lines that name Sahih al-Bukhari and Sahih Muslim by number. The
 * explanation is an optional layer; the reading's text remains Sunnah.com's
 * (owner decision, 1.3).
 */
object Explanations {

    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }
    private const val WORKBOOK = "https://hadeethenc.com/en/browse/download/en"
    private const val CARD = "https://hadeethenc.com/api/v1/hadeeths/one/?lang=en&id="
    private const val SOURCE = "HadeethEnc.com"

    fun fetch(root: File): Int {
        val dir = File(root, "content/raw/hadeethenc")
        dir.mkdirs()
        val workbook = File(dir, "eng.xlsx")
        if (!workbook.isFile) {
            println("explanations: fetching the English workbook")
            if (!download(WORKBOOK, workbook)) {
                println("explanations: the workbook could not be fetched")
                return 1
            }
        }
        val (version, rows) = parseWorkbook(workbook)
        if (rows.isEmpty()) {
            println("explanations: the workbook has no rows")
            return 1
        }
        println("explanations: " + rows.size + " rows, English version " + version)
        val matched = ArrayList<SourceExplanation>()
        var skipped = 0
        for ((index, row) in rows.withIndex()) {
            val card = File(dir, "one-" + row.id + ".json")
            val reference = if (card.isFile) {
                referenceOf(card.readText())
            } else {
                val body = http(CARD + row.id)
                if (body != null) {
                    card.writeText(body)
                    referenceOf(body)
                } else {
                    null
                }.also { Thread.sleep(120) }
            }
            if (reference.isNullOrBlank()) {
                skipped++
            } else {
                matched.add(
                    SourceExplanation(
                        id = row.id,
                        reference = reference,
                        titleEn = row.titleEn,
                        hadithEn = row.hadithEn,
                        explanationEn = row.explanationEn,
                        benefitsEn = row.benefitsEn,
                        gradeEn = row.gradeEn,
                        takhrijEn = row.takhrijEn,
                        link = row.link,
                    )
                )
            }
            if ((index + 1) % 100 == 0) println("explanations: " + (index + 1) + " of " + rows.size)
        }
        File(dir, "explanations.json").writeText(
            json.encodeToString(
                buildJsonArray {
                    for (row in matched) {
                        add(
                            buildJsonObject {
                                put("id", row.id)
                                put("reference", row.reference)
                                put("titleEn", row.titleEn)
                                put("hadithEn", row.hadithEn)
                                put("explanationEn", row.explanationEn)
                                put("benefitsEn", row.benefitsEn)
                                put("gradeEn", row.gradeEn)
                                put("takhrijEn", row.takhrijEn)
                                put("link", row.link)
                            }
                        )
                    }
                }
            ) + System.lineSeparator()
        )
        File(dir, "meta.json").writeText(
            json.encodeToString(
                buildJsonObject {
                    put("source", SOURCE)
                    put("version", version)
                    put("rows", rows.size)
                    put("matched", matched.size)
                    put("skipped", skipped)
                }
            ) + System.lineSeparator()
        )
        println("explanations: " + matched.size + " rows carry a reference, " + skipped + " skipped")
        return if (matched.isEmpty()) 1 else 0
    }

    fun read(root: File): List<SourceExplanation> {
        val file = File(root, "content/raw/hadeethenc/explanations.json")
        if (!file.isFile) return emptyList()
        val array = json.parseToJsonElement(file.readText()).jsonArray
        return array.mapNotNull { element ->
            val row = element.jsonObject
            val reference = row["reference"]?.jsonPrimitive?.content.orEmpty()
            if (reference.isBlank()) return@mapNotNull null
            SourceExplanation(
                row["id"]?.jsonPrimitive?.content.orEmpty(),
                reference,
                row["titleEn"]?.jsonPrimitive?.content.orEmpty(),
                row["hadithEn"]?.jsonPrimitive?.content.orEmpty(),
                row["explanationEn"]?.jsonPrimitive?.content.orEmpty(),
                row["benefitsEn"]?.jsonPrimitive?.content.orEmpty(),
                row["gradeEn"]?.jsonPrimitive?.content.orEmpty(),
                row["takhrijEn"]?.jsonPrimitive?.content.orEmpty(),
                row["link"]?.jsonPrimitive?.content.orEmpty(),
            )
        }
    }

    fun meta(root: File): Pair<String, Int> {
        val file = File(root, "content/raw/hadeethenc/meta.json")
        if (!file.isFile) return "" to 0
        val row = json.parseToJsonElement(file.readText()).jsonObject
        return (row["version"]?.jsonPrimitive?.content.orEmpty() to
            (row["rows"]?.jsonPrimitive?.content?.toIntOrNull() ?: 0))
    }

    private fun referenceOf(body: String): String? = runCatching {
        json.parseToJsonElement(body).jsonObject["reference"]?.jsonPrimitive?.content
    }.getOrNull()

    private fun download(url: String, file: File): Boolean {
        var last: Throwable? = null
        repeat(3) { attempt ->
            try {
                val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 20_000
                    readTimeout = 120_000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "Hadith/1.3 (offline hadith reader)")
                }
                connection.connect()
                val code = connection.responseCode
                if (code in 200..299) {
                    connection.inputStream.use { input ->
                        file.outputStream().use { output -> input.copyTo(output) }
                    }
                    return true
                }
                last = IllegalStateException("HTTP " + code + " for " + url)
                connection.disconnect()
            } catch (e: Throwable) {
                last = e
            }
            Thread.sleep(500L * (attempt + 1))
        }
        println("explanations: " + (last?.message ?: "download failed"))
        return false
    }

    private fun http(address: String): String? {
        var last: Throwable? = null
        repeat(3) { attempt ->
            try {
                val connection = (URL(address).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 20_000
                    readTimeout = 60_000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "Hadith/1.3 (offline hadith reader)")
                }
                connection.connect()
                val code = connection.responseCode
                if (code in 200..299) {
                    return connection.inputStream.bufferedReader().use { it.readText() }
                }
                last = IllegalStateException("HTTP " + code + " for " + address)
                connection.disconnect()
            } catch (e: Throwable) {
                last = e
            }
            Thread.sleep(500L * (attempt + 1))
        }
        println("explanations: " + (last?.message ?: "request failed"))
        return null
    }

    private data class Row(
        val id: String,
        val reference: String = "",
        val titleEn: String,
        val hadithEn: String,
        val explanationEn: String,
        val benefitsEn: String,
        val gradeEn: String,
        val takhrijEn: String,
        val link: String,
    )

    private fun parseWorkbook(file: File): Pair<String, List<Row>> {
        ZipFile(file).use { zip ->
            val shared = zip.getInputStream(zip.getEntry("xl/sharedStrings.xml"))
                .bufferedReader().use { it.readText() }
            val strings = Regex("(?s)<si>(.*?)</si>").findAll(shared).map { match ->
                Regex("(?s)<t[^>]*>(.*?)</t>").findAll(match.groupValues[1])
                    .joinToString("") { unescape(it.groupValues[1]) }
            }.toList()
            val version = Regex("\\(v([0-9.]+)\\)").find(strings.firstOrNull().orEmpty())
                ?.groupValues?.get(1).orEmpty()
            val sheet = zip.getInputStream(zip.getEntry("xl/worksheets/sheet1.xml"))
                .bufferedReader().use { it.readText() }
            val rows = Regex("(?s)<row[^>]*>(.*?)</row>").findAll(sheet).map { match ->
                val cells = HashMap<String, String>()
                Regex("(?s)<c r=\"([A-Z]+)\\d+\"([^>]*?)(?:/>|>(.*?)</c>)").findAll(match.groupValues[1]).forEach { cell ->
                    val column = cell.groupValues[1]
                    val attributes = cell.groupValues[2]
                    val value = Regex("(?s)<v>(.*?)</v>").find(cell.groupValues[3])
                        ?.groupValues?.get(1).orEmpty()
                    cells[column] = if (attributes.contains("t=\"s\"")) {
                        strings.getOrNull(value.toIntOrNull() ?: -1).orEmpty()
                    } else {
                        unescape(value)
                    }
                }
                cells
            }.toList()
            val header = rows.getOrNull(1) ?: return version to emptyList()
            val column = header.entries.associate { (key, value) -> value to key }
            val data = rows.drop(2).mapNotNull { row ->
                val id = row[column["id"] ?: "A"] ?: return@mapNotNull null
                if (id.isBlank()) return@mapNotNull null
                Row(
                    id = id,
                    titleEn = row[column["title"] ?: "C"].orEmpty(),
                    hadithEn = row[column["hadith_text"] ?: "E"].orEmpty(),
                    explanationEn = row[column["explanation"] ?: "G"].orEmpty(),
                    benefitsEn = row[column["benefits"] ?: "I"].orEmpty(),
                    gradeEn = row[column["grade"] ?: "L"].orEmpty(),
                    takhrijEn = row[column["takhrij"] ?: "M"].orEmpty(),
                    link = row[column["link"] ?: "O"].orEmpty(),
                )
            }
            return version to data
        }
    }

    private fun unescape(text: String): String = text
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")
        .replace("&#39;", "'")
        .replace(Regex("&#x([0-9a-fA-F]+);")) { match ->
            match.groupValues[1].toIntOrNull(16)?.let { String(Character.toChars(it)) } ?: match.value
        }
        .replace(Regex("&#([0-9]+);")) { match ->
            match.groupValues[1].toIntOrNull()?.let { String(Character.toChars(it)) } ?: match.value
        }
}
