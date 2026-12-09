package io.github.muntasimulhaque.hadith.data

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import java.io.File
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
 * version into filesDir and opened read only (owner decision, 0.1).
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

    companion object {
        const val ASSET = "hadith.db"
        const val FILE = "hadith.db"

        fun open(context: Context): ContentDatabase {
            try {
                val target = File(context.filesDir, FILE)
                val version = versionCode(context)
                val assetVersion = assetContentVersion(context)
                val copied = context.getSharedPreferences("content", Context.MODE_PRIVATE)
                val copiedVersion = copied.getLong("copied_version", -1)
                val copiedContent = copied.getString("content_version", null)
                if (!target.isFile || copiedVersion != version || copiedContent != assetVersion) {
                    copyAsset(context, target)
                    copied.edit()
                        .putLong("copied_version", version)
                        .putString("content_version", assetVersion)
                        .apply()
                }
                val db = SQLiteDatabase.openDatabase(
                    target.absolutePath,
                    null,
                    SQLiteDatabase.OPEN_READONLY,
                )
                val contentVersion = meta(db, "content_version") ?: "unknown"
                return ContentDatabase(db, contentVersion, target)
            } catch (e: IOException) {
                throw ContentException(storage = true, cause = e)
            } catch (e: Throwable) {
                throw ContentException(storage = false, cause = e)
            }
        }

        private fun copyAsset(context: Context, target: File, name: String = ASSET) {
            target.parentFile?.mkdirs()
            val temp = File(target.absolutePath + ".part")
            context.assets.open(name).use { input ->
                temp.outputStream().use { output ->
                    input.copyTo(output, 1 shl 16)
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
