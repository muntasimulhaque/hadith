package io.github.muntasimulhaque.hadith.data

import android.content.Context
import androidx.core.content.edit
import io.github.muntasimulhaque.hadith.core.Reference

/**
 * The two small things the first frame cannot wait for: where the reader
 * stands, and what they kept.
 *
 * They live in a plain SharedPreferences file, read synchronously, because the
 * reading opens on the last hadith before its first frame and a DataStore read
 * on this phone measured 2.4 seconds (owner decision, 0.1). Everything the
 * settings hold, which no frame waits on, stays in DataStore.
 */
class FastStore(context: Context) {

    private val store = context.getSharedPreferences("reader", Context.MODE_PRIVATE)

    fun lastRead(): Reference? = store.getString(KEY_LAST, null)?.let { Reference.parse(it) }

    fun setLastRead(reference: Reference) {
        store.edit { putString(KEY_LAST, reference.toString()) }
    }

    /** The saved hadith, newest first. */
    fun saved(): List<Reference> =
        store.getString(KEY_SAVED, null)
            ?.split('\n')
            ?.mapNotNull { Reference.parse(it.trim()) }
            .orEmpty()

    fun save(reference: Reference) {
        val current = saved()
        if (reference in current) return
        val text = (listOf(reference.toString()) + current.map { it.toString() }).joinToString("\n")
        store.edit { putString(KEY_SAVED, text) }
    }

    fun remove(reference: Reference) {
        val text = saved().filter { it != reference }.map { it.toString() }.joinToString("\n")
        store.edit { putString(KEY_SAVED, text) }
    }

    private companion object {
        const val KEY_LAST = "last_read"
        const val KEY_SAVED = "saved"
    }
}
