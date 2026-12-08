package io.github.muntasimulhaque.hadith.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.store by preferencesDataStore("hadith")

/** The reader's settings, and the two small lists the app keeps. */
class Preferences(private val context: Context) {

    private object Key {
        val language = stringPreferencesKey("language")
        val theme = stringPreferencesKey("theme")
        val textStep = intPreferencesKey("text_step")
        val english = booleanPreferencesKey("translation_english")
        val bangla = stringPreferencesKey("translation_bangla")
        val daily = booleanPreferencesKey("daily")
        val dailyMinute = intPreferencesKey("daily_minute")
        val dailyOffered = booleanPreferencesKey("daily_offered")
    }

    /** Everything the settings hold, read once and handed in one emission. */
    val all: Flow<Snapshot> = context.store.data.map { data ->
        Snapshot(
            language = data[Key.language] ?: "system",
            theme = data[Key.theme] ?: "system",
            textStep = data[Key.textStep] ?: 3,
            english = data[Key.english] ?: true,
            bangla = data[Key.bangla],
            daily = data[Key.daily] ?: false,
            dailyMinute = data[Key.dailyMinute] ?: 7 * 60,
            dailyOffered = data[Key.dailyOffered] ?: false,
        )
    }

    data class Snapshot(
        val language: String,
        val theme: String,
        val textStep: Int,
        val english: Boolean,
        val bangla: String?,
        val daily: Boolean,
        val dailyMinute: Int,
        val dailyOffered: Boolean,
    )

    val language: Flow<String> = context.store.data.map { it[Key.language] ?: "system" }
    val theme: Flow<String> = context.store.data.map { it[Key.theme] ?: "system" }
    val textStep: Flow<Int> = context.store.data.map { it[Key.textStep] ?: 3 }
    val english: Flow<Boolean> = context.store.data.map { it[Key.english] ?: true }
    val bangla: Flow<String?> = context.store.data.map { it[Key.bangla] }
    val daily: Flow<Boolean> = context.store.data.map { it[Key.daily] ?: false }
    val dailyMinute: Flow<Int> = context.store.data.map { it[Key.dailyMinute] ?: 7 * 60 }
    val dailyOffered: Flow<Boolean> = context.store.data.map { it[Key.dailyOffered] ?: false }

    suspend fun setLanguage(value: String) = context.store.edit { it[Key.language] = value }
    suspend fun setTheme(value: String) = context.store.edit { it[Key.theme] = value }
    suspend fun setTextStep(value: Int) = context.store.edit { it[Key.textStep] = value.coerceIn(1, 5) }
    suspend fun setEnglish(value: Boolean) = context.store.edit { it[Key.english] = value }
    suspend fun setBangla(value: String?) = context.store.edit {
        if (value == null) it.remove(Key.bangla) else it[Key.bangla] = value
    }
    suspend fun setDaily(value: Boolean) = context.store.edit { it[Key.daily] = value }
    suspend fun setDailyMinute(value: Int) = context.store.edit { it[Key.dailyMinute] = value.coerceIn(0, 1439) }
    suspend fun setDailyOffered() = context.store.edit { it[Key.dailyOffered] = true }


}
