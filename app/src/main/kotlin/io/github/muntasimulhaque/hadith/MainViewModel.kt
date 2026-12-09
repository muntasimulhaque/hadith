package io.github.muntasimulhaque.hadith

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.muntasimulhaque.hadith.core.Book
import io.github.muntasimulhaque.hadith.core.ChapterPlace
import io.github.muntasimulhaque.hadith.core.Collection
import io.github.muntasimulhaque.hadith.core.Hadith
import io.github.muntasimulhaque.hadith.core.ReadingItem
import io.github.muntasimulhaque.hadith.core.Reference
import io.github.muntasimulhaque.hadith.core.SearchQuery
import io.github.muntasimulhaque.hadith.core.joinWindows
import io.github.muntasimulhaque.hadith.core.place
import io.github.muntasimulhaque.hadith.daily.DailyHadithScheduler
import io.github.muntasimulhaque.hadith.data.ContentDatabase
import io.github.muntasimulhaque.hadith.data.ContentException
import io.github.muntasimulhaque.hadith.data.ContentState
import io.github.muntasimulhaque.hadith.data.SearchHit
import io.github.muntasimulhaque.hadith.feature.browse.BrowseUi
import io.github.muntasimulhaque.hadith.feature.search.SearchUi
import io.github.muntasimulhaque.hadith.feature.settings.SettingsUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Where the reader stands in a book: which book, and which narration of it. */
data class Position(val book: Book, val inBook: Int)

/** The one state the app draws, and the one place it changes. */
data class AppState(
    val content: ContentState = ContentState.Loading,
    val theme: String = "system",
    val dark: Boolean = false,
    val step: Int = 3,
    val english: Boolean = true,
    val collection: Collection = Collection.Bukhari,
    val items: List<ReadingItem> = emptyList(),
    val atStart: Boolean = true,
    val atEnd: Boolean = true,
    val saved: List<String> = emptyList(),
    val sheet: Sheet = Sheet.None,
    val cardHadith: Hadith? = null,
    val position: Position? = null,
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

/**
 * The one state the app draws, changed only through atomic updates from any
 * thread, so a preference arriving on IO can never overwrite a page that just
 * loaded (owner decision, 0.3).
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val graph = (application as HadithApp).graph
    private val prefs = graph.preferences

    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = _state

    private var searchJob: Job? = null
    private var lastSavedPosition: String? = null

    init {
        viewModelScope.launch(Dispatchers.IO) {
            prefs.all.collectLatest { snapshot ->
                _state.update { current ->
                    current.copy(
                        theme = snapshot.theme,
                        dark = isDark(snapshot.theme),
                        step = snapshot.textStep,
                        english = snapshot.english,
                        daily = snapshot.daily,
                        dailyMinute = snapshot.dailyMinute,
                        settings = current.settings.copy(
                            theme = snapshot.theme,
                            step = snapshot.textStep,
                            english = snapshot.english,
                            dailyEnabled = snapshot.daily,
                            dailyMinute = snapshot.dailyMinute,
                        ),
                        search = current.search.copy(step = snapshot.textStep, translation = snapshot.english),
                        browse = current.browse.copy(step = snapshot.textStep),
                    )
                }
            }
        }
        val info = application.packageManager.getPackageInfo(application.packageName, 0)
        val version = info.versionName ?: ""
        _state.update { it.copy(version = version, settings = it.settings.copy(version = version)) }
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
        _state.update { it.copy(content = ContentState.Loading) }
        viewModelScope.launch {
            try {
                val database = withContext(Dispatchers.IO) { graph.database }
                val count = withContext(Dispatchers.IO) { graph.reading.count(Collection.Bukhari) }
                _state.update {
                    it.copy(
                        content = ContentState.Ready(database.contentVersion),
                        search = it.search.copy(collectionTitles = titles()),
                    )
                }
                val reference = withContext(Dispatchers.IO) { graph.fast.lastRead() }
                    ?: Reference(Collection.Bukhari, "1")
                val savedNow = withContext(Dispatchers.IO) { graph.fast.saved().map { r -> r.toString() } }
                _state.update { it.copy(saved = savedNow) }
                open(reference, scroll = true)
                if (count == 0) _state.update { it.copy(content = ContentState.Failed(storage = false)) }
            } catch (e: ContentException) {
                Log.e(ContentDatabase.TAG, "the content could not be opened", e)
                _state.update { it.copy(content = ContentState.Failed(storage = e.storage)) }
            } catch (e: Throwable) {
                Log.e(ContentDatabase.TAG, "the content could not be opened", e)
                _state.update { it.copy(content = ContentState.Failed(storage = false)) }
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
            val firstSort = withContext(Dispatchers.IO) {
                graph.reading.firstOf(hadith.reference.collection)?.sort
            }
            val firstEntrySort = items.filterIsInstance<ReadingItem.Entry>().firstOrNull()?.hadith?.sort
            _state.update { current ->
                val sheetNow = current.sheet
                val cardNow = if (sheetNow is Sheet.Card) hadith else current.cardHadith
                current.copy(
                    collection = hadith.reference.collection,
                    items = items,
                    atStart = firstSort != null && firstEntrySort == firstSort,
                    atEnd = false,
                    scrollTo = if (scroll) {
                        items.indexOfFirst { it is ReadingItem.Entry && it.hadith.sort == hadith.sort }
                            .takeIf { it >= 0 }
                    } else {
                        null
                    },
                    sheet = if (sheetNow is Sheet.Card) Sheet.Card(hadith.reference) else sheetNow,
                    cardHadith = cardNow,
                    search = current.search.copy(collectionTitles = titles()),
                )
            }
        }
    }

    /** Opens the card for [reference], from the reading when it is there. */
    fun openCard(reference: Reference) {
        val inWindow = _state.value.items.filterIsInstance<ReadingItem.Entry>()
            .firstOrNull { it.hadith.reference == reference }?.hadith
        _state.update { it.copy(sheet = Sheet.Card(reference), cardHadith = inWindow ?: it.cardHadith) }
        if (inWindow == null) {
            viewModelScope.launch {
                val hadith = withContext(Dispatchers.IO) { graph.search.resolve(reference) } ?: return@launch
                _state.update { current ->
                    val sheetNow = current.sheet
                    if (sheetNow is Sheet.Card && sheetNow.reference == reference) {
                        current.copy(cardHadith = hadith)
                    } else {
                        current
                    }
                }
            }
        }
    }

    fun scrolled(index: Int) {
        val items = _state.value.items
        if (index !in items.indices) return
        val entryIndex = (index until items.size).firstOrNull { items[it] is ReadingItem.Entry } ?: return
        val entry = items[entryIndex] as ReadingItem.Entry
        val reference = entry.hadith.reference
        if (lastSavedPosition != reference.toString()) {
            lastSavedPosition = reference.toString()
            graph.fast.setLastRead(reference)
            // The cue: the nearest book head above the narration the reader
            // stands on (owner decision, 0.3).
            val book = items.subList(0, entryIndex + 1)
                .filterIsInstance<ReadingItem.BookHead>()
                .lastOrNull()?.book
            val position = book?.let { Position(it, entry.hadith.inBookNumber) }
            _state.update { current -> if (position != null) current.copy(position = position) else current }
            if (entry.hadith.inBookNumber >= 50 && !_state.value.daily && _state.value.sheet == Sheet.None) offer()
        }
        if (index < 8 && !_state.value.atStart) loadPrevious()
        if (index > items.size - 8 && !_state.value.atEnd) loadNext()
    }

    private var offering = false

    private fun offer() {
        if (offering) return
        offering = true
        viewModelScope.launch {
            if (!prefs.dailyOffered.first()) _state.update { it.copy(sheet = Sheet.DailyOffer) }
        }
    }

    fun loadPrevious() {
        val current = _state.value
        val first = current.items.filterIsInstance<ReadingItem.Entry>().firstOrNull() ?: return
        if (current.atStart) return
        viewModelScope.launch {
            val collectionFirst = withContext(Dispatchers.IO) {
                graph.reading.firstOf(current.collection)?.sort ?: 0
            }
            if (first.hadith.sort <= collectionFirst) {
                _state.update { it.copy(atStart = true) }
                return@launch
            }
            val from = (first.hadith.sort - PREVIOUS).coerceAtLeast(collectionFirst)
            val page = withContext(Dispatchers.IO) {
                graph.reading.window(current.collection, from, first.hadith.sort - from)
            }
            _state.update { latest ->
                val joined = joinWindows(page, latest.items)
                val firstSort = latest.items.filterIsInstance<ReadingItem.Entry>().firstOrNull()?.hadith?.sort
                val at = joined.indexOfFirst { it is ReadingItem.Entry && it.hadith.sort == firstSort }
                latest.copy(
                    items = joined,
                    atStart = from <= collectionFirst,
                    scrollTo = at.takeIf { it >= 0 },
                )
            }
        }
    }

    fun loadNext() {
        val current = _state.value
        val last = current.items.filterIsInstance<ReadingItem.Entry>().lastOrNull() ?: return
        if (current.atEnd) return
        viewModelScope.launch {
            val more = withContext(Dispatchers.IO) {
                graph.reading.window(current.collection, last.hadith.sort + 1, WINDOW)
            }
            val entries = more.count { it is ReadingItem.Entry }
            _state.update { latest ->
                latest.copy(items = joinWindows(latest.items, more), atEnd = entries < WINDOW)
            }
        }
    }

    fun scrollHandled() {
        _state.update { it.copy(scrollTo = null) }
    }

    fun sheet(sheet: Sheet) {
        _state.update { it.copy(sheet = sheet) }
    }

    fun closeSheet() {
        _state.update { it.copy(sheet = Sheet.None, cardHadith = null) }
    }

    fun snackbar(text: String?) {
        _state.update { it.copy(snackbar = text) }
    }

    fun toggleSaved(reference: Reference) {
        if (reference in graph.fast.saved()) {
            graph.fast.remove(reference)
            snackbar(getApplication<Application>().getString(io.github.muntasimulhaque.hadith.feature.reading.R.string.saved_removed))
        } else {
            graph.fast.save(reference)
            snackbar(getApplication<Application>().getString(io.github.muntasimulhaque.hadith.feature.reading.R.string.saved_added))
        }
        _state.update { it.copy(saved = graph.fast.saved().map { r -> r.toString() }) }
        loadSavedHadiths()
    }

    fun search(text: String) {
        _state.update { it.copy(search = it.search.copy(query = text, ran = false)) }
        searchJob?.cancel()
        if (text.isBlank()) {
            _state.update {
                it.copy(search = it.search.copy(results = emptyList(), jumps = emptyList(), searching = false, failed = false, ran = false))
            }
            return
        }
        searchJob = viewModelScope.launch {
            delay(60)
            _state.update { it.copy(search = it.search.copy(searching = true, failed = false)) }
            try {
                when (val query = SearchQuery.parse(text)) {
                    SearchQuery.Empty -> _state.update {
                        it.copy(search = it.search.copy(results = emptyList(), jumps = emptyList(), searching = false, ran = true))
                    }
                    is SearchQuery.NumberJump -> {
                        val jumps = withContext(Dispatchers.IO) { graph.search.jump(query.base, query.suffix) }
                        _state.update {
                            it.copy(search = it.search.copy(jumps = jumps, results = emptyList(), searching = false, ran = true))
                        }
                    }
                    is SearchQuery.ReferenceJump -> {
                        val hit = withContext(Dispatchers.IO) { graph.search.resolve(query.reference) }
                        _state.update {
                            it.copy(search = it.search.copy(jumps = listOfNotNull(hit), results = emptyList(), searching = false, ran = true))
                        }
                    }
                    is SearchQuery.Text -> {
                        val filter = _state.value.search.filter
                        val hits: List<SearchHit> = withContext(Dispatchers.IO) {
                            graph.search.search(query, filter, limit = 100)
                        }
                        _state.update {
                            it.copy(search = it.search.copy(results = hits, jumps = emptyList(), searching = false, ran = true))
                        }
                    }
                }
            } catch (e: Throwable) {
                _state.update { it.copy(search = it.search.copy(searching = false, failed = true, ran = true)) }
            }
        }
    }

    fun searchFilter(collection: Collection?) {
        _state.update { it.copy(search = it.search.copy(filter = collection)) }
        search(_state.value.search.query)
    }

    fun setTheme(value: String) = viewModelScope.launch { prefs.setTheme(value) }
    fun setStep(value: Int) = viewModelScope.launch { prefs.setTextStep(value) }
    fun setEnglish(value: Boolean) = viewModelScope.launch { prefs.setEnglish(value) }

    fun setDaily(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setDaily(enabled)
            if (enabled) {
                DailyHadithScheduler.schedule(getApplication(), prefs.dailyMinute.first())
            } else {
                DailyHadithScheduler.cancel(getApplication())
            }
        }
    }

    fun setDailyMinute(minute: Int) {
        viewModelScope.launch {
            prefs.setDailyMinute(minute)
            if (_state.value.daily) DailyHadithScheduler.schedule(getApplication(), minute)
            _state.update { it.copy(sheet = Sheet.None) }
        }
    }

    fun declineOffer() {
        viewModelScope.launch {
            prefs.setDailyOffered()
            _state.update { it.copy(sheet = Sheet.None) }
        }
    }

    fun acceptOffer(permissionNeeded: Boolean, grant: () -> Unit) {
        viewModelScope.launch {
            prefs.setDailyOffered()
            if (permissionNeeded) {
                grant()
            } else {
                setDaily(true)
                _state.update { it.copy(sheet = Sheet.DailyHour) }
            }
        }
    }

    fun toggleCollection(collection: Collection) {
        if (collection == _state.value.collection) return
        _state.update { it.copy(browse = it.browse.copy(collection = collection)) }
        viewModelScope.launch {
            val hadith = withContext(Dispatchers.IO) { graph.reading.firstOf(collection) }
            if (hadith != null) open(hadith.reference, scroll = true)
        }
    }

    /** The chapter the reader stands in, by its book and its id. */
    fun currentPlace(): ChapterPlace? =
        (_state.value.items.filterIsInstance<ReadingItem.Entry>().firstOrNull())?.hadith?.place

    fun browseFilter(text: String) {
        _state.update { it.copy(browse = it.browse.copy(filter = text)) }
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
            val current = _state.value
            val books = withContext(Dispatchers.IO) { graph.reading.books(current.collection) }
            val chapters = withContext(Dispatchers.IO) { graph.reading.chapters(current.collection) }
            val counts = withContext(Dispatchers.IO) {
                mapOf(
                    Collection.Bukhari to graph.reading.count(Collection.Bukhari),
                    Collection.Muslim to graph.reading.count(Collection.Muslim),
                )
            }
            val place = current.items.filterIsInstance<ReadingItem.Entry>().firstOrNull()?.hadith?.place
            _state.update { latest ->
                latest.copy(
                    browse = latest.browse.copy(
                        collection = latest.collection,
                        books = books,
                        chapters = chapters,
                        counts = counts,
                        savedCount = latest.saved.size,
                        current = place,
                        step = latest.step,
                    ),
                )
            }
        }
    }

    private fun loadSavedHadiths() {
        viewModelScope.launch {
            val hadiths = withContext(Dispatchers.IO) {
                graph.fast.saved().mapNotNull { graph.search.resolve(it) }
            }
            _state.update { it.copy(savedHadiths = hadiths) }
        }
    }

    companion object {
        const val EXTRA = "hadith.reference"
        private const val WINDOW = 200
        private const val PREVIOUS = 100
    }
}
