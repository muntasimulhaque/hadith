package io.github.muntasimulhaque.hadith.data

import android.content.Context

/**
 * The app's one wiring: the database, its repositories, and the reader's own
 * settings. Built once in the application, closed never: the process ends it.
 */
class Graph(private val context: Context) {

    val preferences = Preferences(context.applicationContext)
    val fast = FastStore(context.applicationContext)

    private var opened: ContentDatabase? = null

    val database: ContentDatabase
        @Synchronized get() {
            opened?.let { return it }
            val db = ContentDatabase.open(context.applicationContext)
            opened = db
            return db
        }

    val reading: ReadingRepository by lazy { ReadingRepository(database.query) }
    val search: SearchRepository by lazy { SearchRepository(database.query) }
}
