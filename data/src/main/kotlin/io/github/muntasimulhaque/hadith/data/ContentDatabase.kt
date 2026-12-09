package io.github.muntasimulhaque.hadith.data

import android.content.Context
import androidx.core.content.edit
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteDatabaseCorruptException
import android.database.sqlite.SQLiteException
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/** A failure the reading can show in the reader's words, never a crash. */
class ContentException(val storage: Boolean, cause: Throwable? = null) :
    Exception(if (storage) "no space" else "the text could not be opened", cause)

/**
 * The content database on the phone.
 *
 * The file ships inside the app with its search index already built by tools,
 * because an index of this size would cost the phone seconds and battery on
 * its first run, and the speed gates ask for one. It is copied once per content
 * version into filesDir and opened read only (owner decision, 0.1). A fresh
 * copy is verified before it is trusted, read write, because validating an
 * FTS index needs a writable handle; a copy that will not open is replaced
 * once before the reader is told (owner decision, 0.3).
 */
class ContentDatabase private constructor(
    private val db: SQLiteDatabase,
    val contentVersion: String,
    val onDevice: File,
) {

    fun raw(): SQLiteDatabase = db

    fun close() {
        db.close()
    }

    fun query(sql: String, vararg args: String): Cursor = db.rawQuery(sql, args)

    /** The repositories' door: every statement runs through bound arguments. */
    val query: Query = Query { sql, args -> CursorRows(db.rawQuery(sql, args)) }

    companion object {
        const val TAG = "HadithContent"
        const val ASSET = "hadith.db"
        const val FILE = "hadith.db"

        fun open(context: Context): ContentDatabase = open(context, retry = true)

        private fun open(context: Context, retry: Boolean): ContentDatabase {
            val target = File(context.filesDir, FILE)
            try {
                if (copyIfStale(context, target)) verify(target)
                val db = SQLiteDatabase.openDatabase(
                    target.absolutePath,
                    null,
                    SQLiteDatabase.OPEN_READONLY,
                )
                val contentVersion = meta(db, "content_version") ?: "unknown"
                return ContentDatabase(db, contentVersion, target)
            } catch (e: IOException) {
                throw ContentException(storage = true, cause = e)
            } catch (e: SQLiteException) {
                // A copy that will not open is replaced once, then the reader is
                // told. Retry used to retry the same broken file (owner decision, 0.3).
                if (!retry) throw ContentException(storage = false, cause = e)
                target.delete()
                File(target.absolutePath + ".part").delete()
                context.getSharedPreferences("content", Context.MODE_PRIVATE).edit { clear() }
                return open(context, retry = false)
            } catch (e: Throwable) {
                throw ContentException(storage = false, cause = e)
            }
        }

        /**
         * The one check a fresh copy earns: quick_check, read write, because
         * validating an FTS inverted index on a read only database reports
         * "attempt to write a readonly database" as corruption (measured on
         * the owner's emulator, owner decision, 0.3). Later launches trust
         * the copy: it arrived by rename, whole or not at all.
         */
        private fun verify(target: File) {
            val db = SQLiteDatabase.openDatabase(
                target.absolutePath,
                null,
                SQLiteDatabase.OPEN_READWRITE,
            )
            try {
                val verdict = db.rawQuery("PRAGMA quick_check", null).use { cursor ->
                    if (cursor.moveToNext()) cursor.getString(0) else "error"
                }
                if (verdict != "ok") {
                    throw SQLiteDatabaseCorruptException("quick_check said " + verdict)
                }
            } finally {
                db.close()
            }
        }

        /** Copies the asset when the copy on the phone is stale. True when it copied. */
        private fun copyIfStale(context: Context, target: File): Boolean {
            val version = versionCode(context)
            val assetVersion = assetContentVersion(context)
            val copied = context.getSharedPreferences("content", Context.MODE_PRIVATE)
            val stale = !target.isFile || copied.getLong("copied_version", -1) != version ||
                copied.getString("content_version", null) != assetVersion
            if (!stale) return false
            copyAsset(context, target)
            copied.edit {
                putLong("copied_version", version)
                putString("content_version", assetVersion)
            }
            return true
        }

        private fun copyAsset(context: Context, target: File) {
            target.parentFile?.mkdirs()
            val temp = File(target.absolutePath + ".part")
            context.assets.open(ASSET).use { input ->
                FileOutputStream(temp).use { output ->
                    input.copyTo(output, 1 shl 16)
                    output.flush()
                    output.fd.sync()
                }
            }
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
        }

        /** The content version the APK carries, read from its manifest asset. */
        private fun assetContentVersion(context: Context): String? =
            runCatching {
                context.assets.open("content-manifest.json").bufferedReader().use { reader ->
                    Regex("\"contentVersion\"\\s*:\\s*\"([^\"]+)\"").find(reader.readText())?.groupValues?.get(1)
                }
            }.getOrNull()

        private fun meta(db: SQLiteDatabase, key: String): String? =
            db.rawQuery("SELECT value FROM meta WHERE key = ?", arrayOf(key)).use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }

        private fun versionCode(context: Context): Long {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            return if (android.os.Build.VERSION.SDK_INT >= 28) info.longVersionCode
            else @Suppress("DEPRECATION") info.versionCode.toLong()
        }
    }
}
