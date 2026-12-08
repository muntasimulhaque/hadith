package io.github.muntasimulhaque.hadith

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.muntasimulhaque.hadith.core.Collection
import io.github.muntasimulhaque.hadith.core.Hadith
import io.github.muntasimulhaque.hadith.core.ReadingItem
import io.github.muntasimulhaque.hadith.core.Reference
import io.github.muntasimulhaque.hadith.core.SearchQuery
import io.github.muntasimulhaque.hadith.daily.DailyHadithScheduler
import io.github.muntasimulhaque.hadith.data.ContentException
import io.github.muntasimulhaque.hadith.data.ContentState
import io.github.muntasimulhaque.hadith.data.SearchHit
import io.github.muntasimulhaque.hadith.feature.browse.BrowseUi
import io.github.muntasimulhaque.hadith.feature.search.SearchUi
import io.github.muntasimulhaque.hadith.feature.settings.SettingsUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The one state the app draws, and the one place it changes. */
data class AppState(
    val content: ContentState = ContentState.Loading,
    val language: String = "system",
    val theme: String = "system",
    val dark: Boolean = false,
    val step: Int = 3,
    val english: Boolean = true,
    val banglaId: String? = null,
    val collection: Collection = Collection.Bukhari,
    val items: List<ReadingItem> = emptyList(),
    val atStart: Boolean = true,
    val atEnd: Boolean = true,
    val saved: List<String> = emptyList(),
    val sheet: Sheet = Sheet.None,
    val search: SearchUi = SearchUi(),
    val browse: BrowseUi = BrowseUi(),
    val settings: SettingsUi = SettingsUi(),
    val savedHadiths: List<Hadith> = emptyList(),
    val snackbar: String? = null,
    val daily: Boolean = false,
    val dailyMinute: Int = 7 * 60,
    val dailyBlocked: Boolean = false,
    val scrollTo: Int? = null,
    val version: String = "",
)

/** The sheets the app can raise, one at a time. */
sealed interface Sheet {
    data object None : Sheet
    data class Card(val reference: Reference) : Sheet
    data object Search : Sheet
    data object Browse : Sheet
    data object Saved : Sheet
    data object Settings : Sheet
    data object About : Sheet
    data object Privacy : Sheet
    data object DailyOffer : Sheet
    data object DailyHour : Sheet
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val graph = (application as HadithApp).graph
    private val prefs = graph.preferences

    var state by mutableStateOf(AppState())
        private set

    private var searchJob: Job? = null
    private var lastSavedPosition: String? = null

    init {
        viewModelScope.launch(Dispatchers.IO) {
            prefs.all.collectLatest { snapshot ->
                state = state.copy(
                    language = snapshot.language,
                    theme = snapshot.theme,
                    dark = isDark(snapshot.theme),
                    step = snapshot.textStep,
                    english = snapshot.english,
                    banglaId = snapshot.bangla,
                    daily = snapshot.daily,
                    dailyMinute = snapshot.dailyMinute,
                    settings = state.settings.copy(
                        language = snapshot.language,
                        theme = snapshot.theme,
                        step = snapshot.textStep,
                        english = snapshot.english,
                        bangla = snapshot.bangla,
                        dailyEnabled = snapshot.daily,
                        dailyMinute = snapshot.dailyMinute,
                    ),
                    search = state.search.copy(step = snapshot.textStep, translation = snapshot.english),
                    browse = state.browse.copy(step = snapshot.textStep),
                )
            }
        }
        val info = application.packageManager.getPackageInfo(application.packageName, 0)
        val version = info.versionName ?: "0.1"
        state = state.copy(version = version, settings = state.settings.copy(version = version))
        prepare()
    }

    private fun isDark(theme: String): Boolean = when (theme) {
        "dark" -> true
        "light" -> false
        else -> (getApplication<Application>().resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
    }

    /** Copies the database, then opens on the hadith the reader left. */
    fun prepare() {
        state = state.copy(content = ContentState.Loading)
        viewModelScope.launch {
            try {
                val database = withContext(Dispatchers.IO) { graph.database }

                val count = withContext(Dispatchers.IO) { graph.reading.count(Collection.Bukhari) }
                state = state.copy(
                    content = ContentState.Ready(database.contentVersion, database.translations),
                    settings = state.settings.copy(translations = database.translations),
                    search = state.search.copy(collectionTitles = titles()),
                )

                val reference = graph.fast.lastRead() ?: Reference(Collection.Bukhari, "1")
                state = state.copy(saved = graph.fast.saved().map { it.toString() })
                open(reference, scroll = true)
                if (count == 0) state = state.copy(content = ContentState.Failed(storage = false))
            } catch (e: ContentException) {
                state = state.copy(content = ContentState.Failed(storage = e.storage))
            } catch (e: Throwable) {
                state = state.copy(content = ContentState.Failed(storage = false))
            }
        }
    }

    private fun titles(): Map<Collection, String> = mapOf(
        Collection.Bukhari to getApplication<Application>().getString(R.string.collection_bukhari),
        Collection.Muslim to getApplication<Application>().getString(R.string.collection_muslim),
    )

    fun openFromIntent(intent: android.content.Intent?) {
        val reference = intent?.getStringExtra(EXTRA)?.let { Reference.parse(it) } ?: return
        open(reference, scroll = true)
    }

    /** Moves the reading to [reference], loading the window that holds it. */
    fun open(reference: Reference, scroll: Boolean) {
        viewModelScope.launch {
            val hadith = withContext(Dispatchers.IO) { graph.search.resolve(reference) } ?: return@launch
            val items = withContext(Dispatchers.IO) {
                graph.reading.window(hadith.reference.collection, (hadith.sort - 1).coerceAtLeast(0), WINDOW)
            }

            state = state.copy(
                collection = hadith.reference.collection,
                items = items,
                atStart = items.firstOrNull { it is ReadingItem.Entry }?.let { (it as ReadingItem.Entry).hadith.sort } == 0,
                atEnd = false,
                scrollTo = if (scroll) items.indexOfFirst { it is ReadingItem.Entry && it.hadith.sort == hadith.sort } else null,
                sheet = if (state.sheet is Sheet.Card) Sheet.Card(hadith.reference) else state.sheet,
                search = state.search.copy(
                    collectionTitles = titles(),
                    results = if (state.sheet is Sheet.Search) state.search.results else state.search.results,
                    ran = state.search.ran,
                ),
            )
        }
    }

    fun scrolled(index: Int) {
        val items = state.items
        if (index !in items.indices) return
        val entry = items.drop(index).firstOrNull { it is ReadingItem.Entry } as? ReadingItem.Entry ?: return
        val reference = entry.hadith.reference
        if (lastSavedPosition != reference.toString()) {
            lastSavedPosition = reference.toString()
            graph.fast.setLastRead(reference)
            if (entry.hadith.inBookNumber >= 50 && !state.daily && state.sheet == Sheet.None) offer()
        }
        if (index < 8 && !state.atStart) loadPrevious()
        if (index > items.size - 8 && !state.atEnd) loadNext()
    }

    private var offering = false

    private fun offer() {
        if (offering) return
        offering = true
        viewModelScope.launch {
            if (!prefs.dailyOffered.first()) state = state.copy(sheet = Sheet.DailyOffer)
        }
    }

    fun loadPrevious() {
        val first = state.items.firstOrNull { it is ReadingItem.Entry } as? ReadingItem.Entry ?: return
        if (first.hadith.sort == 0) {
            state = state.copy(atStart = true)
            return
        }
        val from = (first.hadith.sort - PREVIOUS).coerceAtLeast(0)
        viewModelScope.launch {
            val older = withContext(Dispatchers.IO) {
                graph.reading.window(state.collection, from, first.hadith.sort - from)
            }
            val added = older.size
            state = state.copy(
                items = older + state.items,
                atStart = from == 0,
                scrollTo = added,
            )
        }
    }

    fun loadNext() {
        val last = state.items.lastOrNull { it is ReadingItem.Entry } as? ReadingItem.Entry ?: return
        viewModelScope.launch {
            val more = withContext(Dispatchers.IO) {
                graph.reading.window(state.collection, last.hadith.sort + 1, WINDOW)
            }
            val entries = more.count { it is ReadingItem.Entry }
            state = state.copy(items = state.items + more, atEnd = entries < WINDOW)
        }
    }

    fun scrollHandled() {
        state = state.copy(scrollTo = null)
    }

    fun sheet(sheet: Sheet) {
        state = state.copy(sheet = sheet)
    }

    fun closeSheet() {
        state = state.copy(sheet = Sheet.None)
    }

    fun snackbar(text: String?) {
        state = state.copy(snackbar = text)
    }

    fun toggleSaved(reference: Reference) {
        if (reference in graph.fast.saved()) {
            graph.fast.remove(reference)
            snackbar(getApplication<Application>().getString(io.github.muntasimulhaque.hadith.feature.reading.R.string.saved_removed))
        } else {
            graph.fast.save(reference)
            snackbar(getApplication<Application>().getString(io.github.muntasimulhaque.hadith.feature.reading.R.string.saved_added))
        }
        state = state.copy(saved = graph.fast.saved().map { it.toString() })
        loadSavedHadiths()
    }

    fun search(text: String) {
        state = state.copy(search = state.search.copy(query = text, ran = false))
        searchJob?.cancel()
        if (text.isBlank()) {
            state = state.copy(search = state.search.copy(results = emptyList(), jumps = emptyList(), searching = false, failed = false, ran = false))
            return
        }
        searchJob = viewModelScope.launch {
            delay(120)
            state = state.copy(search = state.search.copy(searching = true, failed = false))
            try {
                when (val query = SearchQuery.parse(text)) {
                    SearchQuery.Empty -> state = state.copy(search = state.search.copy(results = emptyList(), jumps = emptyList(), searching = false, ran = true))
                    is SearchQuery.NumberJump -> {
                        val jumps = withContext(Dispatchers.IO) { graph.search.jump(query.base, query.suffix) }
                        state = state.copy(search = state.search.copy(jumps = jumps, results = emptyList(), searching = false, ran = true))
                    }
                    is SearchQuery.ReferenceJump -> {
                        val hit = withContext(Dispatchers.IO) { graph.search.resolve(query.reference) }
                        state = state.copy(search = state.search.copy(jumps = listOfNotNull(hit), results = emptyList(), searching = false, ran = true))
                    }
                    is SearchQuery.Text -> {
                        val hits: List<SearchHit> = withContext(Dispatchers.IO) {
                            graph.search.search(query, state.search.filter, state.settings.translations.firstOrNull { it.id == state.banglaId }, limit = 100)
                        }
                        state = state.copy(search = state.search.copy(results = hits, jumps = emptyList(), searching = false, ran = true))
                    }
                }
            } catch (e: Throwable) {
                state = state.copy(search = state.search.copy(searching = false, failed = true, ran = true))
            }
        }
    }

    fun searchFilter(collection: Collection?) {
        state = state.copy(search = state.search.copy(filter = collection))
        search(state.search.query)
    }

    fun setLanguage(value: String) = viewModelScope.launch { prefs.setLanguage(value) }
    fun setTheme(value: String) = viewModelScope.launch { prefs.setTheme(value) }
    fun setStep(value: Int) = viewModelScope.launch { prefs.setTextStep(value) }
    fun setEnglish(value: Boolean) = viewModelScope.launch { prefs.setEnglish(value) }
    fun setBangla(value: String?) = viewModelScope.launch { prefs.setBangla(value) }

    fun setDaily(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setDaily(enabled)
            if (enabled) {
                DailyHadithScheduler.schedule(getApplication(), state.dailyMinute)
            } else {
                DailyHadithScheduler.cancel(getApplication())
            }
        }
    }

    fun setDailyMinute(minute: Int) {
        viewModelScope.launch {
            prefs.setDailyMinute(minute)
            if (state.daily) DailyHadithScheduler.schedule(getApplication(), minute)
            state = state.copy(sheet = Sheet.None)
        }
    }

    fun declineOffer() {
        viewModelScope.launch {
            prefs.setDailyOffered()
            state = state.copy(sheet = Sheet.None)
        }
    }

    fun acceptOffer(permissionNeeded: Boolean, grant: () -> Unit) {
        viewModelScope.launch {
            prefs.setDailyOffered()
            if (permissionNeeded) {
                grant()
            } else {
                setDaily(true)
                state = state.copy(sheet = Sheet.DailyHour)
            }
        }
    }

    fun toggleCollection(collection: Collection) {
        if (collection == state.collection) return
        val hadith = graph.reading.firstOf(collection)
        if (hadith != null) open(hadith.reference, scroll = true)
        state = state.copy(browse = state.browse.copy(collection = collection))
    }

    /** The hadith of a card whose window has moved on. */
    fun hadithOf(reference: Reference): Hadith? =
        runCatching { graph.search.resolve(reference) }.getOrNull()

    /** Every translation the install carries, English first. */
    fun translations(): List<io.github.muntasimulhaque.hadith.data.ContentDatabase.Translation> =
        runCatching { graph.database.translations }.getOrDefault(emptyList())

    fun currentChapterId(): String? =
        (state.items.firstOrNull { it is ReadingItem.Entry } as? ReadingItem.Entry)?.hadith?.chapterId

    fun browseFilter(text: String) {
        state = state.copy(browse = state.browse.copy(filter = text))
    }

    /** Opens the first narration of a chapter, from Browse. */
    fun openChapter(chapter: io.github.muntasimulhaque.hadith.core.Chapter) {
        viewModelScope.launch {
            val first = withContext(Dispatchers.IO) {
                graph.reading.window(chapter.collection, chapter.sort, 1)
                    .filterIsInstance<ReadingItem.Entry>().firstOrNull()?.hadith
            }
            closeSheet()
            if (first != null) open(first.reference, scroll = true)
        }
    }

    fun markOfferMade() {
        viewModelScope.launch { prefs.setDailyOffered() }
    }

    fun loadBrowse() {
        viewModelScope.launch {
            val books = withContext(Dispatchers.IO) { graph.reading.books(state.collection) }
            val chapters = withContext(Dispatchers.IO) { graph.reading.chapters(state.collection) }
            val counts = withContext(Dispatchers.IO) {
                mapOf(
                    Collection.Bukhari to graph.reading.count(Collection.Bukhari),
                    Collection.Muslim to graph.reading.count(Collection.Muslim),
                )
            }
            val current = (state.items.firstOrNull { it is ReadingItem.Entry } as? ReadingItem.Entry)?.hadith
            state = state.copy(
                browse = state.browse.copy(
                    collection = state.collection,
                    books = books,
                    chapters = chapters,
                    counts = counts,
                    savedCount = state.saved.size,
                    currentChapter = current?.chapterId,
                    filter = state.browse.filter,
                    step = state.step,
                ),
            )
        }
    }

    private fun loadSavedHadiths() {
        viewModelScope.launch {
            val hadiths = withContext(Dispatchers.IO) {
                graph.fast.saved().mapNotNull { graph.search.resolve(it) }
            }
            state = state.copy(savedHadiths = hadiths)
        }
    }

    companion object {
        const val EXTRA = "hadith.reference"
        private const val WINDOW = 200
        private const val PREVIOUS = 100
    }
}
