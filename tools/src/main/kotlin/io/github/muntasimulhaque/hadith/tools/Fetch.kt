package io.github.muntasimulhaque.hadith.tools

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

    fun api(): Int {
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
            if (get("https://api.sunnah.com/v1/collections/" + name, File(dir, "collection-" + name + ".json"), headers) != 0) return 1
            val books = File(dir, "books-" + name + ".json")
            if (getPaged("https://api.sunnah.com/v1/collections/" + name + "/books", books, headers) != 0) return 1
            val numbers = bookNumbers(books)
            for (book in numbers) {
                if (getPaged("https://api.sunnah.com/v1/collections/" + name + "/books/" + book + "/chapters", File(dir, "chapters-" + name + "-" + book + ".json"), headers) != 0) return 1
                if (getPaged("https://api.sunnah.com/v1/collections/" + name + "/books/" + book + "/hadiths", File(dir, "hadiths-" + name + "-" + book + ".json"), headers) != 0) return 1
            }
        }
        File(dir, "read-at.txt").writeText(java.time.Instant.now().toString())
        return 0
    }

    private fun bookNumbers(file: File): List<String> {
        val text = file.readText()
        return Regex("\"bookNumber\"\\s*:\\s*\"(\\d+)\"").findAll(text).map { it.groupValues[1] }.distinct().toList()
    }

    private fun getPaged(url: String, file: File, headers: Map<String, String>): Int {
        if (file.isFile && file.length() > 2) {
            println("have " + file.name)
            return 0
        }
        val pages = ArrayList<String>()
        var page = 1
        while (true) {
            val body = read(url + "?limit=100&page=" + page, headers) ?: return 1
            val data = dataOf(body)
            if (data.isEmpty()) break
            pages.add(data)
            val total = Regex("\"total\"\\s*:\\s*(\\d+)").find(body)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            if (pages.size * 100 >= total) break
            page++
        }
        file.writeText("{\"data\":[" + pages.joinToString(",") + "]}")
        println("got " + file.name + " (" + pages.size + " page(s))")
        return 0
    }

    /** The array inside a paginated response's "data" key, or the body itself. */
    private fun dataOf(body: String): String {
        val start = body.indexOf("\"data\"")
        if (start < 0) return body
        val open = body.indexOf('[', start)
        if (open < 0) return ""
        var depth = 0
        for (i in open until body.length) {
            when (body[i]) {
                '[' -> depth++
                ']' -> {
                    depth--
                    if (depth == 0) return body.substring(open + 1, i)
                }
            }
        }
        return ""
    }

    private fun get(url: String, file: File, headers: Map<String, String>): Int {
        if (file.isFile && file.length() > 2) {
            println("have " + file.name)
            return 0
        }
        val body = read(url, headers) ?: return 1
        file.writeText(body)
        println("got " + file.name)
        return 0
    }

    private fun read(url: String, headers: Map<String, String>): String? {
        repeat(3) { attempt ->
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
                if (connection.responseCode < 500) return null
            } catch (e: Exception) {
                println("failed " + e.message + " " + url)
            }
            Thread.sleep(1000L * (attempt + 1))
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
