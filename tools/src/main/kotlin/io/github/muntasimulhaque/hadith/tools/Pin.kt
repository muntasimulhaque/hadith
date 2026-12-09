package io.github.muntasimulhaque.hadith.tools

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File

/**
 * The pin: the one line that says which content a release carries.
 *
 * A release never calls Sunnah.com. The database is published once as a release
 * asset named by its own hash, and this pin names that hash; the build
 * downloads the asset, compares the hash, and stops if it is not the pinned
 * one. The asset is published by hand after a refresh, never by a release
 * (owner decision, 0.1).
 */
class Pin(private val root: File) {

    fun print(): Int {
        val manifest = File(root, "content/manifest.json")
        if (!manifest.isFile) {
            println("pin: content/manifest.json is missing; build the content first")
            return 1
        }
        val json = Json.parseToJsonElement(manifest.readText()).jsonObject
        val database = json["database"]?.jsonObject ?: return fail()
        val sha = database["sha256"]?.jsonPrimitive?.content ?: return fail()
        val bytes = database["bytes"]?.jsonPrimitive?.content ?: return fail()
        val version = json["contentVersion"]?.jsonPrimitive?.content ?: return fail()
        println("{")
        println("  \"tag\": \"content-" + sha.take(12) + "\",")
        println("  \"asset\": \"hadith.db\",")
        println("  \"manifest\": \"manifest.json\",")
        println("  \"sha256\": \"" + sha + "\",")
        println("  \"bytes\": " + bytes + ",")
        println("  \"contentVersion\": \"" + version + "\",")
        println("  \"source\": \"Sunnah.com API v1\",")
        println("  \"note\": \"The database a release downloads and verifies; published once by hand from a proved build.\"")
        println("}")
        age(version)
        return 0
    }

    /** True when the file on disk is exactly the pinned bytes. */
    fun check(): Int {
        val pinFile = File(root, "content/pin.json")
        val db = File(root, "content/hadith.db")
        if (!pinFile.isFile) {
            println("pin: content/pin.json is missing")
            return 1
        }
        if (!db.isFile) {
            println("pin: content/hadith.db is missing")
            return 1
        }
        val json = Json.parseToJsonElement(pinFile.readText()).jsonObject
        val sha = json["sha256"]?.jsonPrimitive?.content ?: return fail()
        val bytes = json["bytes"]?.jsonPrimitive?.content?.toLongOrNull() ?: return fail()
        val actual = Manifest.sha256(db)
        if (actual != sha) {
            println("pin: the database is not the pinned one: " + actual + ", pinned " + sha)
            return 1
        }
        if (db.length() != bytes) {
            println("pin: the database is " + db.length() + " bytes, pinned " + bytes)
            return 1
        }
        println("pin: ok (" + bytes + " bytes, " + sha.take(12) + ")")
        return 0
    }

    /**
     * The monthly refresh is a task, not a hope: it falls due thirty days after
     * the content version's own date, and a session reads that here (owner
     * decision, 0.1).
     */
    private fun age(version: String) {
        val parts = version.split(".")
        if (parts.size < 3) return
        val built = runCatching { java.time.LocalDate.of(parts[0].toInt(), parts[1].toInt(), parts[2].toInt()) }.getOrNull() ?: return
        val today = java.time.LocalDate.now()
        val days = java.time.temporal.ChronoUnit.DAYS.between(built, today)
        val due = built.plusDays(30)
        val state = if (days >= 30) "the monthly refresh is due" else "the next monthly refresh falls due on " + due
        println("# content version " + version + " is " + days + " day(s) old; " + state)
    }

    private fun fail(): Int {
        println("pin: the manifest has no database hash")
        return 1
    }
}
