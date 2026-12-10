package io.github.muntasimulhaque.hadith.data

import android.content.Context
import androidx.core.content.edit
import io.github.muntasimulhaque.hadith.core.Reference

/**
 * The small things the first frame cannot wait for: where the reader stands,
 * what they kept, and the display choices that decide how the first page
 * looks.
 *
 * They live in a plain SharedPreferences file, read synchronously, because the
 * reading opens on the last hadith before its first frame and a DataStore read
 * on this phone measured 2.4 seconds (owner decision, 0.1; 0.4). The rest of
 * the settings, which no frame waits on, stays in DataStore.
 */
class FastStore(context: Context) {

    private val store = context.getSharedPreferences("reader", Context.MODE_PRIVATE)

    fun lastRead(): Reference? = store.getString(KEY_LAST, null)?.let { Reference.parse(it) }

    /** The reader's last places, newest first, at most [HISTORY_CAP]. */
    fun history(): List<Reference> =
        store.getString(KEY_HISTORY, null)
            ?.split('\n')
            ?.mapNotNull { Reference.parse(it.trim()) }
            .orEmpty()

    /**
     * The first visible item's own scroll offset, so a long hadith opens on
     * the line the reader left, not at its first word (owner decision, 0.5).
     */
    fun lastOffset(): Int = store.getInt(KEY_LAST_OFFSET, 0).coerceAtLeast(0)

    fun setLastRead(reference: Reference, offset: Int) {
        val next = historyAfter(history(), reference)
        store.edit {
            putString(KEY_LAST, reference.toString())
            putInt(KEY_LAST_OFFSET, offset.coerceAtLeast(0))
            putString(KEY_HISTORY, next.joinToString("\n") { it.toString() })
        }
    }

    fun keepScreenOn(): Boolean? =
        if (store.contains(KEY_KEEP_SCREEN_ON)) store.getBoolean(KEY_KEEP_SCREEN_ON, true) else null

    fun setKeepScreenOn(value: Boolean) {
        if (keepScreenOn() != value) store.edit { putBoolean(KEY_KEEP_SCREEN_ON, value) }
    }

    // The four settings that shape the first frame are mirrored here. A
    // DataStore read can take seconds on this phone, and a reader who chose
    // the night page must not see a white flash before it arrives (0.4).
    fun theme(): String? = store.getString(KEY_THEME, null)

    fun setTheme(value: String) {
        if (theme() != value) store.edit { putString(KEY_THEME, value) }
    }

    fun textStep(): Int? = store.getInt(KEY_STEP, -1).takeIf { it in 1..5 }

    fun setTextStep(value: Int) {
        val step = value.coerceIn(1, 5)
        if (textStep() != step) store.edit { putInt(KEY_STEP, step) }
    }

    fun english(): Boolean? = if (store.contains(KEY_ENGLISH)) store.getBoolean(KEY_ENGLISH, true) else null

    fun setEnglish(value: Boolean) {
        if (english() != value) store.edit { putBoolean(KEY_ENGLISH, value) }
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
        const val KEY_LAST_OFFSET = "last_read_offset"
        const val KEY_HISTORY = "last_read_history"
        const val KEY_SAVED = "saved"
        const val KEY_THEME = "theme"
        const val KEY_STEP = "text_step"
        const val KEY_ENGLISH = "translation_english"
        const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
    }
}
