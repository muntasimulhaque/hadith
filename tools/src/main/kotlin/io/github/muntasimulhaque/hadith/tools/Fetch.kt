package io.github.muntasimulhaque.hadith.tools

import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.net.HttpURLConnection
import java.net.URI

/**
 * Reads the raw content into content/raw/, once.
 *
 * `fetch --dev` takes the two public JSON sets the development database is
 * built from; `fetch` takes Sunnah.com's API, one request a second, with the
 * key in SUNNAH_API_KEY, and caches every response so a rebuild never touches
 * the network (owner decision, 0.1).
 */
class Fetch(private val root: File) {

    /**
     * Sunnah.com's plan: five requests a second and five thousand a day.
     *
     * The budget is a small file beside the cache, so a second run on the same
     * day continues the count instead of starting again, and a run that has
     * spent the day stops with a sentence rather than a 429. The pace is one
     * request every 300 milliseconds, which is under the per-second cap with
     * margin (owner decision, 0.1).
     */
    private class Budget(private val file: File) {
        private var day: String = java.time.LocalDate.now().toString()
        private var count: Int = 0
        private var last: Long = 0

        init {
            runCatching {
                val text = file.readText()
                val savedDay = Regex("\"day\"\\s*:\\s*\"(\\d{4}-\\d{2}-\\d{2})\"").find(text)?.groupValues?.get(1)
                val savedCount = Regex("\"count\"\\s*:\\s*(\\d+)").find(text)?.groupValues?.get(1)?.toIntOrNull()
                if (savedDay == day && savedCount != null) count = savedCount
            }
        }

        fun take() {
            val today = java.time.LocalDate.now().toString()
            if (today != day) {
                day = today
                count = 0
            }
            if (count >= DAILY) {
                throw IllegalStateException(
                    "the day's budget of " + DAILY + " requests is spent; Sunnah.com's plan does not allow more today"
                )
            }
            val wait = PACE_MS - (System.currentTimeMillis() - last)
            if (wait > 0) Thread.sleep(wait)
            last = System.currentTimeMillis()
            count++
            file.parentFile?.mkdirs()
            file.writeText("{\"day\":\"" + day + "\",\"count\":" + count + "}")
        }

        val spent: Int get() = count
    }

    private val budget = Budget(File(root, "content/raw/sunnah/usage.json"))

    companion object {
        const val PACE_MS = 500L
        const val DAILY = 4500
    }

    fun dev(): Int {
        val dir = File(root, "content/raw/dev")
        dir.mkdirs()
        val sources = listOf(
            "ara-bukhari.min.json" to "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/ara-bukhari.min.json",
            "eng-bukhari.min.json" to "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/eng-bukhari.min.json",
            "eng-muslim.min.json" to "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/eng-muslim.min.json",
            "hf-muslim.json" to "https://huggingface.co/datasets/meeAtif/hadith_datasets/resolve/main/Sahih%20Muslim.json",
            "hf-bukhari.json" to "https://huggingface.co/datasets/meeAtif/hadith_datasets/resolve/main/Sahih%20al-Bukhari.json",
        )
        for ((name, url) in sources) {
            val file = File(dir, name)
            if (file.isFile && file.length() > 1024) {
                println("have " + name)
                continue
            }
            println("get " + url)
            if (download(url, file, mapOf()) != 0) return 1
        }
        return 0
    }

    /**
     * @param force ask again for every file, which is what a monthly refresh
     *   does: a corrected typo changes no count, so the only way to carry a
     *   correction is to read every page again (owner decision, 0.1). Without
     *   it, a file on disk is never re-asked, so an interrupted refresh resumes.
     */
    fun api(force: Boolean = false): Int {
        val key = System.getenv("SUNNAH_API_KEY")
        if (key.isNullOrBlank()) {
            println("SUNNAH_API_KEY is not set. The key is requested at")
            println("https://github.com/sunnah-com/api/issues/4664 and exported in the shell that runs this command.")
            return 1
        }
        val dir = File(root, "content/raw/sunnah")
        dir.mkdirs()
        val headers = mapOf("X-API-Key" to key)
        for (name in listOf("bukhari", "muslim")) {
            if (get("https://api.sunnah.com/v1/collections/" + name, File(dir, "collection-" + name + ".json"), headers, force) != 0) return 1
            val books = File(dir, "books-" + name + ".json")
            if (getPaged("https://api.sunnah.com/v1/collections/" + name + "/books", books, headers, force) != 0) return 1
            val numbers = bookNumbers(books)
            for (book in numbers) {
                if (getPaged("https://api.sunnah.com/v1/collections/" + name + "/books/" + book + "/chapters", File(dir, "chapters-" + name + "-" + book + ".json"), headers, force) != 0) return 1
                if (getPaged("https://api.sunnah.com/v1/collections/" + name + "/books/" + book + "/hadiths", File(dir, "hadiths-" + name + "-" + book + ".json"), headers, force) != 0) return 1
            }
        }
        File(dir, "read-at.txt").writeText(java.time.Instant.now().toString())
        return 0
    }

    private fun bookNumbers(file: File): List<String> {
        val text = file.readText()
        // Muslim's introduction is published as "introduction", not a number.
        return Regex("\"bookNumber\"\\s*:\\s*\"([^\"]+)\"").findAll(text).map { it.groupValues[1] }.distinct().toList()
    }

    /**
     * One book, one file.
     *
     * The body is parsed, not cut: a chapter's introduction carries HTML with
     * brackets in it, and a hand-counted bracket found the wrong end of the
     * array. The gateway times out on the big books at the bigger page sizes
     * (book 16 of Bukhari answers 10, 5, and 1, and 504 at 25 and 100; book 23
     * fails on a later page at 25), so a book is fetched at the largest page
     * size it takes whole: a page that fails abandons that attempt and the
     * book starts again one size down. A file already on disk is never
     * re-asked (owner decision, 0.1).
     */
    private fun getPaged(url: String, file: File, headers: Map<String, String>, force: Boolean): Int {
        if (!force && file.isFile && file.length() > 2) {
            println("have " + file.name)
            return 0
        }
        for (limit in listOf(25, 10, 5, 1)) {
            val rows = ArrayList<kotlinx.serialization.json.JsonElement>()
            var failed = false
            var total = 0
            var page = 1
            while (true) {
                val body = read(url + "?limit=" + limit + "&page=" + page, headers)
                if (body == null) {
                    failed = true
                    break
                }
                val root = runCatching {
                    kotlinx.serialization.json.Json.parseToJsonElement(body).jsonObject
                }.getOrNull()
                if (root == null) {
                    failed = true
                    break
                }
                if (page == 1) {
                    total = root["total"]?.jsonPrimitive?.content?.toIntOrNull() ?: 0
                }
                val data = root["data"]?.jsonArray ?: break
                if (data.isEmpty()) break
                rows.addAll(data)
                if (rows.size >= total) break
                page++
            }
            if (failed) {
                println("retry " + file.name + " at a smaller page")
                continue
            }
            val out = kotlinx.serialization.json.buildJsonObject {
                put("data", kotlinx.serialization.json.JsonArray(rows))
            }
            file.writeText(out.toString())
            println("got " + file.name + " (" + rows.size + " rows of " + limit + "), " + budget.spent + " requests today")
            return 0
        }
        return 1
    }

    private fun get(url: String, file: File, headers: Map<String, String>, force: Boolean): Int {
        if (!force && file.isFile && file.length() > 2) {
            println("have " + file.name)
            return 0
        }
        val body = read(url, headers) ?: return 1
        file.writeText(body)
        println("got " + file.name)
        return 0
    }

    private fun read(url: String, headers: Map<String, String>): String? {
        repeat(5) { attempt ->
            budget.take()
            try {
                val connection = URI(url).toURL().openConnection() as HttpURLConnection
                connection.setRequestProperty("User-Agent", "hadith-app-content-build")
                for ((name, value) in headers) connection.setRequestProperty(name, value)
                connection.connectTimeout = 30_000
                connection.readTimeout = 60_000
                if (connection.responseCode in 200..299) {
                    return connection.inputStream.bufferedReader().use { it.readText() }
                }
                println("failed " + connection.responseCode + " " + url)
                // 429 is the plan speaking: wait longer than the pace and try
                // again; any other 4xx is a request to stop asking.
                if (connection.responseCode == 429) {
                    Thread.sleep(5000L * (attempt + 1))
                } else if (connection.responseCode < 500) {
                    return null
                }
            } catch (e: Exception) {
                println("failed " + e.message + " " + url)
            }
            // The gateway answers 504 now and then; the wait grows and the
            // file is never rewritten from a failed page (owner decision, 0.1).
            Thread.sleep(2000L * (attempt + 1))
        }
        return null
    }

    private fun download(url: String, file: File, headers: Map<String, String>): Int {
        val body = read(url, headers) ?: return 1
        file.writeText(body)
        println("got " + file.name + " (" + body.length + " chars)")
        return 0
    }
}
