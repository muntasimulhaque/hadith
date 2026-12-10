package io.github.muntasimulhaque.hadith

import android.app.Application
import android.app.NotificationManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.muntasimulhaque.hadith.core.Chapter
import io.github.muntasimulhaque.hadith.core.ChapterPlace
import io.github.muntasimulhaque.hadith.core.Collection
import io.github.muntasimulhaque.hadith.core.Hadith
import io.github.muntasimulhaque.hadith.core.ReaderPlace
import io.github.muntasimulhaque.hadith.core.ReadingItem
import io.github.muntasimulhaque.hadith.core.Reference
import io.github.muntasimulhaque.hadith.core.SearchQuery
import io.github.muntasimulhaque.hadith.core.joinWindows
import io.github.muntasimulhaque.hadith.core.place
import io.github.muntasimulhaque.hadith.core.readerPlace
import io.github.muntasimulhaque.hadith.daily.DailyHadithScheduler
import io.github.muntasimulhaque.hadith.data.ContentDatabase
import io.github.muntasimulhaque.hadith.data.ContentException
import io.github.muntasimulhaque.hadith.data.ContentState
import io.github.muntasimulhaque.hadith.data.Graph
import io.github.muntasimulhaque.hadith.data.SearchHit
import io.github.muntasimulhaque.hadith.feature.browse.BrowseUi
import io.github.muntasimulhaque.hadith.feature.search.SearchUi
import io.github.muntasimulhaque.hadith.feature.settings.SettingsUi
import io.github.muntasimulhaque.hadith.feature.reading.R as ReadingR
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** The one state the app draws, and the one place it changes. */
data class AppState(
    val content: ContentState = ContentState.Loading,
    val theme: String = "system",
    val step: Int = 3,
    val english: Boolean = true,
    val collection: Collection = Collection.Bukhari,
    val items: List<ReadingItem> = emptyList(),
    val atStart: Boolean = true,
    val atEnd: Boolean = true,
    val saved: List<String> = emptyList(),
    val sheet: Sheet = Sheet.None,
    val cardHadith: Hadith? = null,
    val place: ReaderPlace? = null,
    val search: SearchUi = SearchUi(),
    val browse: BrowseUi = BrowseUi(),
    val settings: SettingsUi = SettingsUi(),
    val savedHadiths: List<Hadith> = emptyList(),
    val snackbar: String? = null,
    val snackbarUndo: Reference? = null,
    val daily: Boolean = false,
    val dailyMinute: Int = 7 * 60,
    val dailyBlocked: Boolean = false,
    val scrollTo: Int? = null,
    val scrollOffset: Int = 0,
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
    data object ReadingSettings : Sheet
    data object About : Sheet
    data object Privacy : Sheet
    data object DailyOffer : Sheet
    data object DailyHour : Sheet
}

/**
 * The one state the app draws, changed only through atomic updates from any
 * thread, so a preference arriving on IO can never overwrite a page that just
 * loaded (owner decision, 0.3). An open request carries a generation, so a
 * slow notification intent cannot land after a newer reading (0.4).
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app: Application = application
    private val graph = (application as? HadithApp)?.graph ?: Graph(application)
    private val prefs = graph.preferences

    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = _state

    private var searchJob: Job? = null
    private var olderJob: Job? = null
    private var newerJob: Job? = null
    private var savedJob: Job? = null
    private var browseJob: Job? = null
    private var lastSavedPosition: String? = null
    private var lastSavedOffset: Int = 0
    private var offering = false

    private val openMutex = Mutex()
    private var openGeneration = 0

    @Volatile
    private var pendingOpen: Reference? = null

    /** The sheets below the one on screen. Its top is where Back goes. */
    private val sheetStack = ArrayDeque<Sheet>()

    init {
        val fast = graph.fast
        _state.update {
            it.copy(
                theme = fast.theme() ?: it.theme,
                step = fast.textStep() ?: it.step,
                english = fast.english() ?: it.english,
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            prefs.all.catch { e -> Log.e(ContentDatabase.TAG, "the settings could not be read", e) }.collectLatest { snapshot ->
                try {
                    graph.fast.setTheme(snapshot.theme)
                    graph.fast.setTextStep(snapshot.textStep)
                    graph.fast.setEnglish(snapshot.english)
                } catch (e: Throwable) {
                    Log.e(ContentDatabase.TAG, "the first-frame settings could not be mirrored", e)
                }
                _state.update { current ->
                    current.copy(
                        theme = snapshot.theme,
                        step = snapshot.textStep,
                        english = snapshot.english,
                        daily = snapshot.daily,
                        dailyMinute = snapshot.dailyMinute,
                        dailyBlocked = !notificationsEnabled(),
                        settings = current.settings.copy(
                            theme = snapshot.theme,
                            step = snapshot.textStep,
                            english = snapshot.english,
                            dailyEnabled = snapshot.daily,
                            dailyMinute = snapshot.dailyMinute,
                        ),
                        search = current.search.copy(translation = snapshot.english),
                    )
                }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val snapshot = prefs.all.first()
                if (snapshot.daily) DailyHadithScheduler.restoreScheduled(app, snapshot.dailyMinute)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Log.e(ContentDatabase.TAG, "the daily hadith could not be restored", e)
            }
        }
        val version = try {
            app.packageManager.getPackageInfo(app.packageName, 0).versionName ?: ""
        } catch (e: Throwable) {
            Log.e(ContentDatabase.TAG, "the version could not be read", e)
            ""
        }
        _state.update { it.copy(version = version, settings = it.settings.copy(version = version)) }
        prepare()
    }

    /** True once the splash can step aside: the reading or its failure page. */
    fun isSettled(): Boolean = _state.value.content !is ContentState.Loading

    /** Copies the database, loads the first window, then opens the last page. */
    fun prepare() {
        _state.update { it.copy(content = ContentState.Loading) }
        viewModelScope.launch {
            try {
                val database = withContext(Dispatchers.IO) { graph.database }
                val count = withContext(Dispatchers.IO) { graph.reading.count(Collection.Bukhari) }
                if (count == 0) {
                    _state.update { it.copy(content = ContentState.Failed(storage = false)) }
                    return@launch
                }
                val last = withContext(Dispatchers.IO) { graph.fast.lastRead() }
                val lastOffset = withContext(Dispatchers.IO) { graph.fast.lastOffset() }
                val savedNow = withContext(Dispatchers.IO) {
                    graph.fast.saved().map { reference -> reference.toString() }
                }
                val pending = pendingOpen
                val target = pending ?: last ?: Reference(Collection.Bukhari, "1")
                pendingOpen = null
                val offset = if (pending == null && last != null) lastOffset else 0
                val loaded = loadWindow(target)
                if (loaded == null) {
                    _state.update { it.copy(content = ContentState.Failed(storage = false)) }
                    return@launch
                }
                _state.update { current ->
                    applyWindow(
                        current.copy(
                            content = ContentState.Ready(database.contentVersion),
                            saved = savedNow,
                            search = current.search.copy(collectionTitles = titles()),
                        ),
                        loaded,
                        scroll = true,
                        offset = offset,
                    )
                }
                loadSaved()
                val late = pendingOpen
                if (late != null) {
                    pendingOpen = null
                    open(late, scroll = true)
                }
            } catch (e: CancellationException) {
                throw e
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
        Collection.Bukhari to app.getString(R.string.collection_bukhari),
        Collection.Muslim to app.getString(R.string.collection_muslim),
    )

    private fun shortTitles(): Map<Collection, String> = mapOf(
        Collection.Bukhari to app.getString(R.string.collection_bukhari_short),
        Collection.Muslim to app.getString(R.string.collection_muslim_short),
    )

    fun openFromIntent(intent: android.content.Intent?) {
        val reference = intent?.getStringExtra(EXTRA)?.let { Reference.parse(it) } ?: return
        pendingOpen = reference
        if (_state.value.content is ContentState.Ready) {
            pendingOpen = null
            sheetStack.clear()
            _state.update { it.copy(sheet = Sheet.None, cardHadith = null) }
            open(reference, scroll = true)
        }
    }

    /** Moves the reading to [reference], loading the window that holds it. */
    fun open(reference: Reference, scroll: Boolean) {
        val generation = ++openGeneration
        viewModelScope.launch {
            openMutex.withLock {
                if (generation != openGeneration) return@withLock
                val loaded = try {
                    loadWindow(reference)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    Log.e(ContentDatabase.TAG, "the reading could not be opened", e)
                    snackbar(app.getString(R.string.reading_trouble))
                    return@withLock
                } ?: run {
                    snackbar(app.getString(R.string.reading_trouble))
                    return@withLock
                }
                if (generation != openGeneration) return@withLock
                _state.update { current -> applyWindow(current, loaded, scroll) }
                if (_state.value.sheet == Sheet.Browse) {
                    browseBook(loaded.hadith.bookNumber)
                    loadBrowseData(loaded.hadith.reference.collection)
                }
            }
        }
    }

    private data class WindowLoad(
        val hadith: Hadith,
        val items: List<ReadingItem>,
        val firstSort: Int?,
        val targetIndex: Int,
    )

    private suspend fun loadWindow(reference: Reference): WindowLoad? = withContext(Dispatchers.IO) {
        val hadith = graph.search.resolve(reference) ?: return@withContext null
        val items = graph.reading.window(
            hadith.reference.collection,
            (hadith.sort - 1).coerceAtLeast(0),
            WINDOW,
        )
        val firstSort = graph.reading.firstOf(hadith.reference.collection)?.sort
        val target = items.indexOfFirst { it is ReadingItem.Entry && it.hadith.sort == hadith.sort }
        WindowLoad(hadith, items, firstSort, target)
    }

    private fun applyWindow(current: AppState, loaded: WindowLoad, scroll: Boolean, offset: Int = 0): AppState {
        val firstEntry = loaded.items.filterIsInstance<ReadingItem.Entry>().firstOrNull()
        val target = loaded.targetIndex.coerceAtLeast(0)
        val card = current.sheet is Sheet.Card
        return current.copy(
            collection = loaded.hadith.reference.collection,
            items = loaded.items,
            atStart = loaded.firstSort != null && firstEntry?.hadith?.sort == loaded.firstSort,
            atEnd = false,
            scrollTo = if (scroll) loaded.targetIndex.takeIf { it >= 0 } else null,
            scrollOffset = if (scroll) offset.coerceAtLeast(0) else 0,
            place = readerPlace(loaded.items, target),
            sheet = if (card) Sheet.Card(loaded.hadith.reference) else current.sheet,
            cardHadith = if (card) loaded.hadith else current.cardHadith,
            search = current.search.copy(collectionTitles = titles(), collectionShortTitles = shortTitles()),
        )
    }

    /** Opens the card for [reference], from the reading when it is there. */
    fun openCard(reference: Reference) {
        val inWindow = _state.value.items.filterIsInstance<ReadingItem.Entry>()
            .firstOrNull { it.hadith.reference == reference }?.hadith
        _state.update { it.copy(sheet = Sheet.Card(reference), cardHadith = inWindow ?: it.cardHadith) }
        if (inWindow == null) {
            viewModelScope.launch {
                val hadith = try {
                    withContext(Dispatchers.IO) { graph.search.resolve(reference) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    Log.e(ContentDatabase.TAG, "the card could not be read", e)
                    null
                } ?: return@launch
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

    /**
     * The reader's place, from the first item the eye can see. The bar, the
     * progress line, Browse's chosen chapter, and the saved position all read
     * this one value (owner decision, 0.4).
     */
    fun scrolled(index: Int, offset: Int) {
        val items = _state.value.items
        if (index !in items.indices) return
        val entryIndex = (index until items.size).firstOrNull { items[it] is ReadingItem.Entry } ?: return
        val entry = items[entryIndex] as? ReadingItem.Entry ?: return
        val reference = entry.hadith.reference
        val place = readerPlace(items, index)
        val moved = reference.toString() != lastSavedPosition
        if (moved || offset != lastSavedOffset) {
            lastSavedPosition = reference.toString()
            lastSavedOffset = offset
            try {
                graph.fast.setLastRead(reference, offset)
            } catch (e: Throwable) {
                Log.e(ContentDatabase.TAG, "the reading position could not be saved", e)
            }
            if (place != null && place != _state.value.place) {
                _state.update { it.copy(place = place) }
            }
            if (moved && entry.hadith.inBookNumber >= 50 && !_state.value.daily && _state.value.sheet == Sheet.None) {
                offer()
            }
        } else if (place != null && place != _state.value.place) {
            _state.update { it.copy(place = place) }
        }
    }

    private fun offer() {
        if (offering) return
        offering = true
        viewModelScope.launch {
            try {
                if (!prefs.dailyOffered.first()) {
                    sheet(Sheet.DailyOffer)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Log.e(ContentDatabase.TAG, "the daily offer could not be read", e)
            }
        }
    }

    fun loadPrevious() {
        if (olderJob?.isActive == true) return
        val current = _state.value
        val first = current.items.filterIsInstance<ReadingItem.Entry>().firstOrNull() ?: return
        if (current.atStart) return
        if (current.items.size > MAX_ITEMS) {
            open(first.hadith.reference, scroll = true)
            return
        }
        olderJob = viewModelScope.launch {
            try {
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
                        scrollOffset = 0,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Log.e(ContentDatabase.TAG, "the previous page could not be loaded", e)
                snackbar(app.getString(R.string.reading_trouble))
            } finally {
                olderJob = null
            }
        }
    }

    fun loadNext() {
        if (newerJob?.isActive == true) return
        val current = _state.value
        val last = current.items.filterIsInstance<ReadingItem.Entry>().lastOrNull() ?: return
        if (current.atEnd) return
        if (current.items.size > MAX_ITEMS) {
            open(last.hadith.reference, scroll = true)
            return
        }
        newerJob = viewModelScope.launch {
            try {
                val more = withContext(Dispatchers.IO) {
                    graph.reading.window(current.collection, last.hadith.sort + 1, WINDOW)
                }
                val entries = more.count { it is ReadingItem.Entry }
                _state.update { latest ->
                    latest.copy(items = joinWindows(latest.items, more), atEnd = entries < WINDOW)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Log.e(ContentDatabase.TAG, "the next page could not be loaded", e)
                snackbar(app.getString(R.string.reading_trouble))
            } finally {
                newerJob = null
            }
        }
    }

    fun scrollHandled() {
        _state.update { it.copy(scrollTo = null, scrollOffset = 0) }
    }

    fun sheet(sheet: Sheet) {
        sheetStack.clear()
        _state.update { it.copy(sheet = sheet) }
    }

    fun pushSheet(sheet: Sheet) {
        val current = _state.value.sheet
        if (current != Sheet.None && current != sheet) sheetStack.addLast(current)
        _state.update { it.copy(sheet = sheet) }
    }

    fun replaceSheet(sheet: Sheet) {
        _state.update { it.copy(sheet = sheet) }
    }

    fun closeSheet() {
        val previous = if (sheetStack.isEmpty()) Sheet.None else sheetStack.removeLast()
        _state.update { it.copy(sheet = previous, cardHadith = null) }
    }

    /** Leaves every sheet at once, for a jump from a sheet to the reading. */
    fun closeAllSheets() {
        sheetStack.clear()
        _state.update { it.copy(sheet = Sheet.None, cardHadith = null) }
    }

    fun snackbar(text: String?) {
        _state.update { it.copy(snackbar = text, snackbarUndo = null) }
    }

    fun toggleSaved(reference: Reference) {
        try {
            val current = graph.fast.saved()
            if (reference in current) {
                graph.fast.remove(reference)
                _state.update {
                    it.copy(
                        saved = graph.fast.saved().map { saved -> saved.toString() },
                        snackbar = app.getString(ReadingR.string.saved_removed),
                        snackbarUndo = reference,
                    )
                }
            } else {
                graph.fast.save(reference)
                _state.update {
                    it.copy(
                        saved = graph.fast.saved().map { saved -> saved.toString() },
                        snackbar = app.getString(ReadingR.string.saved_added),
                        snackbarUndo = null,
                    )
                }
            }
            loadSaved()
        } catch (e: Throwable) {
            Log.e(ContentDatabase.TAG, "the saved list could not be changed", e)
            snackbar(app.getString(R.string.reading_trouble))
        }
    }

    fun undoRemove() {
        val reference = _state.value.snackbarUndo ?: return
        try {
            graph.fast.save(reference)
            _state.update {
                it.copy(
                    saved = graph.fast.saved().map { saved -> saved.toString() },
                    snackbar = app.getString(ReadingR.string.saved_added),
                    snackbarUndo = null,
                )
            }
            loadSaved()
        } catch (e: Throwable) {
            Log.e(ContentDatabase.TAG, "the saved hadith could not be restored", e)
            snackbar(app.getString(R.string.reading_trouble))
        }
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
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _state.update { it.copy(search = it.search.copy(searching = false, failed = true, ran = true)) }
            }
        }
    }

    fun searchFilter(collection: Collection?) {
        _state.update { it.copy(search = it.search.copy(filter = collection)) }
        search(_state.value.search.query)
    }

    private fun writePreference(block: suspend () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Log.e(ContentDatabase.TAG, "a setting could not be saved", e)
                _state.update { it.copy(snackbar = app.getString(R.string.reading_trouble)) }
            }
        }
    }

    fun setTheme(value: String) = writePreference {
        prefs.setTheme(value)
        graph.fast.setTheme(value)
    }

    fun setStep(value: Int) = writePreference {
        prefs.setTextStep(value)
        graph.fast.setTextStep(value)
    }

    fun setEnglish(value: Boolean) = writePreference {
        prefs.setEnglish(value)
        graph.fast.setEnglish(value)
    }

    fun setDaily(enabled: Boolean) {
        if (enabled && !notificationsEnabled()) {
            _state.update {
                it.copy(
                    dailyBlocked = true,
                    snackbar = app.getString(R.string.permission_notifications_denied),
                    snackbarUndo = null,
                )
            }
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                prefs.setDaily(enabled)
                if (enabled) {
                    DailyHadithScheduler.schedule(app, prefs.dailyMinute.first())
                } else {
                    DailyHadithScheduler.cancel(app)
                }
                _state.update {
                    it.copy(daily = enabled, dailyBlocked = !notificationsEnabled())
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Log.e(ContentDatabase.TAG, "the daily hadith could not be changed", e)
                _state.update { it.copy(snackbar = app.getString(R.string.reading_trouble)) }
            }
        }
    }

    fun setDailyMinute(minute: Int) {
        if (minute !in 0..1439) return
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    prefs.setDailyMinute(minute)
                    if (_state.value.daily) DailyHadithScheduler.schedule(app, minute)
                }
                _state.update { it.copy(dailyMinute = minute) }
                closeSheet()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Log.e(ContentDatabase.TAG, "the daily time could not be changed", e)
                _state.update { it.copy(snackbar = app.getString(R.string.reading_trouble)) }
            }
        }
    }

    fun declineOffer() {
        markOfferMade()
        closeAllSheets()
    }

    /**
     * Changes the list, not the reading. A reader who opens the other
     * collection in Contents has not asked to leave the page (owner decision, 0.5).
     */
    fun toggleCollection(collection: Collection) {
        if (collection == _state.value.browse.collection) return
        _state.update {
            it.copy(browse = it.browse.copy(collection = collection, book = null, filter = ""))
        }
        loadBrowseData(collection)
    }

    /** The chapter the reader stands in, by its book and its id. */
    fun currentPlace(): ChapterPlace? = _state.value.place?.chapter?.place

    fun browseFilter(text: String) {
        _state.update { it.copy(browse = it.browse.copy(filter = text)) }
    }

    /** Opens the first narration of a chapter, from Browse. */
    fun openChapter(chapter: Chapter) {
        viewModelScope.launch {
            try {
                val first = withContext(Dispatchers.IO) {
                    graph.reading.window(chapter.collection, chapter.sort, 1)
                        .filterIsInstance<ReadingItem.Entry>().firstOrNull()?.hadith
                }
                closeAllSheets()
                if (first != null) open(first.reference, scroll = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Log.e(ContentDatabase.TAG, "the chapter could not be opened", e)
                snackbar(app.getString(R.string.reading_trouble))
            }
        }
    }

    fun markOfferMade() {
        viewModelScope.launch {
            try {
                prefs.setDailyOffered()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Log.e(ContentDatabase.TAG, "the daily offer could not be recorded", e)
            }
        }
    }

    /** Opens Contents on the book the reader stands in. */
    fun loadBrowse() {
        val collection = _state.value.collection
        val book = _state.value.place?.book?.number
        _state.update {
            it.copy(browse = it.browse.copy(collection = collection, book = book, filter = ""))
        }
        loadBrowseData(collection)
    }

    /** Moves Contents one level: all books, or one book's chapters. */
    fun browseBook(book: Int?) {
        _state.update { it.copy(browse = it.browse.copy(book = book, filter = "")) }
    }

    private fun loadBrowseData(collection: Collection) {
        _state.update { it.copy(browse = it.browse.copy(collection = collection)) }
        browseJob?.cancel()
        browseJob = viewModelScope.launch {
            try {
                val books = withContext(Dispatchers.IO) { graph.reading.books(collection) }
                val chapters = withContext(Dispatchers.IO) { graph.reading.chapters(collection) }
                val counts = withContext(Dispatchers.IO) {
                    mapOf(
                        Collection.Bukhari to graph.reading.count(Collection.Bukhari),
                        Collection.Muslim to graph.reading.count(Collection.Muslim),
                    )
                }
                val place = if (_state.value.collection == collection) _state.value.place?.chapter?.place else null
                _state.update { latest ->
                    latest.copy(
                        browse = latest.browse.copy(
                            collection = collection,
                            books = books,
                            chapters = chapters,
                            counts = counts,
                            savedCount = latest.saved.size,
                            current = place,
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Log.e(ContentDatabase.TAG, "browse could not be read", e)
                snackbar(app.getString(R.string.reading_trouble))
            }
        }
    }

    fun loadSaved() {
        savedJob?.cancel()
        savedJob = viewModelScope.launch {
            try {
                val hadiths = withContext(Dispatchers.IO) {
                    graph.fast.saved().mapNotNull { graph.search.resolve(it) }
                }
                _state.update { it.copy(savedHadiths = hadiths) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Log.e(ContentDatabase.TAG, "the saved hadith could not be read", e)
            }
        }
    }

    fun refreshDailyStatus() {
        _state.update { it.copy(dailyBlocked = !notificationsEnabled()) }
    }

    /** The system, the app and the channel all have to allow the nudge. */
    fun canNotify(): Boolean = notificationsEnabled()

    private fun notificationsEnabled(): Boolean {
        return try {
            if (!NotificationManagerCompat.from(app).areNotificationsEnabled()) return false
            if (Build.VERSION.SDK_INT >= 26) {
                val manager = app.getSystemService(NotificationManager::class.java) ?: return true
                val channel = manager.getNotificationChannel(DailyHadithScheduler.CHANNEL) ?: return true
                if (channel.importance == NotificationManager.IMPORTANCE_NONE) return false
            }
            true
        } catch (e: Throwable) {
            Log.e(ContentDatabase.TAG, "the notification state could not be read", e)
            true
        }
    }


    companion object {
        const val EXTRA = "hadith.reference"
        private const val WINDOW = 200
        private const val PREVIOUS = 100
        private const val MAX_ITEMS = 600
    }
}
