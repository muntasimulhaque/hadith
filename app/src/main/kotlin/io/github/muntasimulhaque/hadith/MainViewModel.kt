package io.github.muntasimulhaque.hadith

import android.app.Application
import android.app.NotificationManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.muntasimulhaque.hadith.core.Book
import io.github.muntasimulhaque.hadith.core.Chapter
import io.github.muntasimulhaque.hadith.core.ChapterPlace
import io.github.muntasimulhaque.hadith.core.Collection
import io.github.muntasimulhaque.hadith.core.Explanation
import io.github.muntasimulhaque.hadith.core.Hadith
import io.github.muntasimulhaque.hadith.core.Normalize
import io.github.muntasimulhaque.hadith.core.Reference
import io.github.muntasimulhaque.hadith.core.SearchQuery
import io.github.muntasimulhaque.hadith.core.titleMatches
import io.github.muntasimulhaque.hadith.core.place
import io.github.muntasimulhaque.hadith.daily.DailyHadithScheduler
import io.github.muntasimulhaque.hadith.data.ContentDatabase
import io.github.muntasimulhaque.hadith.data.ContentException
import io.github.muntasimulhaque.hadith.data.ContentState
import io.github.muntasimulhaque.hadith.data.Graph
import io.github.muntasimulhaque.hadith.data.SearchHit
import io.github.muntasimulhaque.hadith.feature.browse.BrowseTab
import io.github.muntasimulhaque.hadith.feature.browse.BrowseUi
import io.github.muntasimulhaque.hadith.feature.reading.ReadingPage
import io.github.muntasimulhaque.hadith.feature.search.SearchUi
import io.github.muntasimulhaque.hadith.feature.settings.SettingsUi
import io.github.muntasimulhaque.hadith.feature.reading.R as ReadingR
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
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
    val keepScreenOn: Boolean = true,
    val collection: Collection = Collection.Bukhari,
    val firstSort: Int = 0,
    val pageCount: Int = 0,
    val pageIndex: Int = 0,
    val jumpToken: Int = 0,
    val initialOffset: Int = 0,
    val offsetSort: Int? = null,
    val pages: Map<Int, ReadingPage> = emptyMap(),
    val hadith: Hadith? = null,
    val book: Book? = null,
    val chapter: Chapter? = null,
    val explanation: Explanation? = null,
    val saved: List<String> = emptyList(),
    val savedHadiths: List<Hadith> = emptyList(),
    val sheet: Sheet = Sheet.None,
    /** The sheet a hadith was opened from, for the phone's Back (owner decision, 0.8). */
    val returnSheet: Sheet? = null,
    /** Whether a fresh Search should take the field; a return to results does not (owner decision, 0.8). */
    val searchFocus: Boolean = true,
    val search: SearchUi = SearchUi(),
    val browse: BrowseUi = BrowseUi(),
    val settings: SettingsUi = SettingsUi(),
    val snackbar: String? = null,
    val snackbarUndo: Reference? = null,
    val daily: Boolean = false,
    val dailyMinute: Int = 7 * 60,
    val dailyBlocked: Boolean = false,
    val version: String = "",
)

/** The sheets the app can raise, one at a time. */
sealed interface Sheet {
    data object None : Sheet
    data object Search : Sheet
    data object Browse : Sheet
    data object Settings : Sheet
    data object Share : Sheet
    data object Explanation : Sheet
    data object About : Sheet
    data object Privacy : Sheet
    data object Daily : Sheet
    data object DailyOffer : Sheet
    data object DailyHour : Sheet
}

/**
 * The one state the app draws, changed only through atomic updates from any
 * thread, so a preference arriving on IO can never overwrite a page that just
 * loaded (owner decision, 0.3). An open request carries a generation, so a
 * slow notification intent cannot land after a newer reading (0.4).
 *
 * The reading is a page: the settled page, not a window's first item, is the
 * reader's place. `sort - firstSort` is the page index, and the page at the
 * index is the one the pager asks for (owner decision, 0.6).
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app: Application = application
    private val graph = (application as? HadithApp)?.graph ?: Graph(application)
    private val prefs = graph.preferences

    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = _state

    private var searchJob: Job? = null
    private var savedJob: Job? = null
    private var historyJob: Job? = null
    private var browseJob: Job? = null
    private var positionJob: Job? = null
    private var lastSavedPosition: String? = null
    private var lastSavedOffset = 0
    private var offering = false
    private var pendingSettle: Int? = null
    private val loadingPages = HashSet<Int>()

    private val openMutex = Mutex()
    private var openGeneration = 0

    @Volatile
    private var pendingOpen: Reference? = null

    /** The sheets below the one on screen. Its top is where Back goes. */
    private val sheetStack = ArrayDeque<Sheet>()

    private data class Library(
        val books: List<Book>,
        val chapters: List<Chapter>,
    ) {
        val bookTitles: Map<String, String> = books.associate { it.collection.id + ":" + it.number to it.titleEn }
        val indexedBooks: List<Pair<Book, List<Normalize.Word>>> = books.map { book ->
            book to Normalize.words(book.titleEn + " " + book.titleAr + " " + book.number)
        }
        val indexedChapters: List<Pair<Chapter, List<Normalize.Word>>> = chapters.map { chapter ->
            chapter to Normalize.words(
                (bookTitles[chapter.collection.id + ":" + chapter.bookNumber] ?: "") + " " +
                    chapter.titleEn + " " + chapter.titleAr + " " + chapter.number
            )
        }
    }

    private var libraryCache: Library? = null
    private val libraryMutex = Mutex()

    init {
        val fast = graph.fast
        _state.update {
            it.copy(
                theme = fast.theme() ?: it.theme,
                step = fast.textStep() ?: it.step,
                english = fast.english() ?: it.english,
                keepScreenOn = fast.keepScreenOn() ?: it.keepScreenOn,
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            prefs.all.catch { e -> Log.e(ContentDatabase.TAG, "the settings could not be read", e) }.collectLatest { snapshot ->
                try {
                    graph.fast.setTheme(snapshot.theme)
                    graph.fast.setTextStep(snapshot.textStep)
                    graph.fast.setEnglish(snapshot.english)
                    graph.fast.setKeepScreenOn(snapshot.keepScreenOn)
                } catch (e: Throwable) {
                    Log.e(ContentDatabase.TAG, "the first-frame settings could not be mirrored", e)
                }
                _state.update { current ->
                    current.copy(
                        theme = snapshot.theme,
                        step = snapshot.textStep,
                        english = snapshot.english,
                        keepScreenOn = snapshot.keepScreenOn,
                        daily = snapshot.daily,
                        dailyMinute = snapshot.dailyMinute,
                        dailyBlocked = !notificationsEnabled(),
                        settings = current.settings.copy(
                            theme = snapshot.theme,
                            step = snapshot.textStep,
                            english = snapshot.english,
                            keepScreenOn = snapshot.keepScreenOn,
                            dailyEnabled = snapshot.daily,
                            dailyMinute = snapshot.dailyMinute,
                        ),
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

    /** Copies the database, opens the last page, and loads the saved list. */
    fun prepare() {
        _state.update { it.copy(content = ContentState.Loading) }
        viewModelScope.launch {
            try {
                // The reader's own small store is read on its own thread while
                // the database opens: on a slow phone the first preferences
                // read measured two seconds, and the reading waited for it
                // after the count had already answered (owner decision, 0.6).
                val fastRead = viewModelScope.async(Dispatchers.IO) {
                    Triple(graph.fast.lastRead(), graph.fast.lastOffset(), graph.fast.saved())
                }
                val database = withContext(Dispatchers.IO) { graph.database }
                val count = withContext(Dispatchers.IO) { graph.reading.count(Collection.Bukhari) }
                if (count == 0) {
                    _state.update { it.copy(content = ContentState.Failed(storage = false)) }
                    return@launch
                }
                val (last, lastOffset, savedRefs) = fastRead.await()
                val savedNow = savedRefs.map { reference -> reference.toString() }
                val pending = pendingOpen
                val target = pending ?: last ?: Reference(Collection.Bukhari, "1")
                pendingOpen = null
                val offset = if (pending == null && last != null) lastOffset else 0
                val opened = withContext(Dispatchers.IO) { loadOpened(target) }
                if (opened == null) {
                    _state.update { it.copy(content = ContentState.Failed(storage = false)) }
                    return@launch
                }
                _state.update { current ->
                    applyOpen(
                        current.copy(
                            content = ContentState.Ready(database.contentVersion),
                            saved = savedNow,
                            settings = current.settings.copy(version = current.version),
                        ),
                        opened,
                        offset,
                        Sheet.None,
                    )
                }
                // The library and the saved list are not on the first frame's
                // path: Contents and Search ask for the library, and the Saved
                // sheet asks for its hadith. Loading them here put 5,225
                // chapter titles and their normalization in the way of the
                // page's own composition (owner decision, 0.6).
                loadPage(opened.index - 1)
                loadPage(opened.index + 1)
                val late = pendingOpen
                if (late != null) {
                    pendingOpen = null
                    open(late)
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

    private fun searchTitles(ui: SearchUi = _state.value.search): SearchUi =
        ui.copy(collectionTitles = titles(), collectionShortTitles = shortTitles())

    private suspend fun library(): Library = libraryMutex.withLock {
        libraryCache ?: withContext(Dispatchers.IO) {
            val books = Collection.entries.flatMap { graph.reading.books(it) }
            val chapters = Collection.entries.flatMap { graph.reading.chapters(it) }
            Library(books, chapters).also { libraryCache = it }
        }
    }

    fun openFromIntent(intent: android.content.Intent?) {
        val reference = intent?.getStringExtra(EXTRA)?.let { Reference.parse(it) } ?: return
        pendingOpen = reference
        if (_state.value.content is ContentState.Ready) {
            pendingOpen = null
            open(reference)
        }
    }

    /** Moves the reading to [reference] and closes every sheet. */
    fun open(reference: Reference) {
        val from = _state.value.sheet
        if (reference == _state.value.hadith?.reference) {
            closeAllSheets()
            return
        }
        val generation = ++openGeneration
        viewModelScope.launch {
            openMutex.withLock {
                if (generation != openGeneration) return@withLock
                val opened = try {
                    withContext(Dispatchers.IO) { loadOpened(reference) }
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
                sheetStack.clear()
                _state.update { current -> applyOpen(current, opened, 0, from) }
                savePosition(opened.hadith.reference, 0)
                loadPage(opened.index - 1)
                loadPage(opened.index + 1)
                if (opened.hadith.inBookNumber >= 50 && !_state.value.daily) offer()
            }
        }
    }

    private data class Opened(
        val hadith: Hadith,
        val page: ReadingPage,
        val collection: Collection,
        val firstSort: Int,
        val pageCount: Int,
        val index: Int,
    )

    private suspend fun loadOpened(reference: Reference): Opened? {
        val hadith = graph.search.resolve(reference) ?: return null
        val collection = hadith.reference.collection
        val first = graph.reading.firstSort(collection) ?: hadith.sort
        val count = graph.reading.count(collection)
        if (count <= 0) return null
        val index = (hadith.sort - first).coerceIn(0, count - 1)
        val page = pageOf(hadith) ?: return null
        return Opened(hadith, page, collection, first, count, index)
    }

    private fun pageOf(hadith: Hadith): ReadingPage? {
        val book = graph.reading.bookOf(hadith)
        val chapter = graph.reading.chapterOf(hadith.reference)
        val chapterStart = chapter != null && chapter.sort == hadith.sort
        val explanation = graph.reading.explanation(hadith)
        return ReadingPage(hadith, book, chapter, chapterStart, explanation)
    }

    private fun applyOpen(current: AppState, opened: Opened, offset: Int, from: Sheet): AppState {
        val pages = LinkedHashMap<Int, ReadingPage>()
        pages[opened.index] = opened.page
        return current.copy(
            collection = opened.collection,
            firstSort = opened.firstSort,
            pageCount = opened.pageCount,
            pageIndex = opened.index,
            jumpToken = current.jumpToken + 1,
            initialOffset = offset.coerceAtLeast(0),
            offsetSort = if (offset > 0) opened.hadith.sort else null,
            pages = pages,
            hadith = opened.hadith,
            book = opened.page.book,
            chapter = opened.page.chapter,
            explanation = opened.page.explanation,
            sheet = Sheet.None,
            returnSheet = from.takeIf { it != Sheet.None },
            search = searchTitles(current.search),
            browse = current.browse.copy(
                current = opened.page.chapter?.place,
                currentReference = opened.hadith.reference,
                currentBookTitle = opened.page.book?.titleEn.orEmpty(),
            ),
        )
    }

    /** Loads the page at [index] into the cache, if it is not there already. */
    fun loadPage(index: Int) {
        if (index !in 0 until _state.value.pageCount) return
        if (_state.value.pages.containsKey(index)) return
        if (!loadingPages.add(index)) return
        val sort = _state.value.firstSort + index
        viewModelScope.launch {
            try {
                val page = withContext(Dispatchers.IO) {
                    val hadith = graph.reading.hadithAt(sort) ?: return@withContext null
                    pageOf(hadith)
                }
                if (page != null) {
                    _state.update { current ->
                        val pages = LinkedHashMap(current.pages)
                        pages[index] = page
                        val keepFrom = current.pageIndex - 8
                        val keepTo = current.pageIndex + 8
                        pages.keys.retainAll { it in keepFrom..keepTo }
                        current.copy(pages = pages)
                    }
                    if (pendingSettle == index) {
                        pendingSettle = null
                        settlePage(index)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Log.e(ContentDatabase.TAG, "a page could not be read", e)
            } finally {
                loadingPages.remove(index)
            }
        }
    }

    /** The pager has settled on [index]: make it the reader's place. */
    fun settlePage(index: Int) {
        if (index !in 0 until _state.value.pageCount) return
        val page = _state.value.pages[index]
        if (page == null) {
            pendingSettle = index
            loadPage(index)
            return
        }
        _state.update { current ->
            current.copy(
                pageIndex = index,
                hadith = page.hadith,
                book = page.book,
                chapter = page.chapter,
                explanation = page.explanation,
                browse = current.browse.copy(
                    current = page.chapter?.place,
                    currentReference = page.hadith.reference,
                    currentBookTitle = page.book?.titleEn.orEmpty(),
                ),
            )
        }
        val offset = if (page.hadith.sort == _state.value.offsetSort) _state.value.initialOffset else 0
        savePosition(page.hadith.reference, offset)
        if (page.hadith.inBookNumber >= 50 && !_state.value.daily && _state.value.sheet == Sheet.None) {
            offer()
        }
    }

    /** The page's vertical offset, debounced before it is written. */
    fun saveOffset(reference: Reference, offset: Int) {
        positionJob?.cancel()
        positionJob = viewModelScope.launch {
            delay(250)
            savePosition(reference, offset)
        }
    }

    private fun savePosition(reference: Reference, offset: Int) {
        val key = reference.toString()
        if (key == lastSavedPosition && offset == lastSavedOffset) return
        lastSavedPosition = key
        lastSavedOffset = offset
        try {
            graph.fast.setLastRead(reference, offset)
        } catch (e: Throwable) {
            Log.e(ContentDatabase.TAG, "the reading position could not be saved", e)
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

    fun sheet(sheet: Sheet) {
        sheetStack.clear()
        _state.update {
            it.copy(
                sheet = sheet,
                returnSheet = null,
                searchFocus = if (sheet == Sheet.Search) true else it.searchFocus,
            )
        }
    }

    fun pushSheet(sheet: Sheet) {
        val current = _state.value.sheet
        if (current != Sheet.None && current != sheet) sheetStack.addLast(current)
        _state.update {
            it.copy(
                sheet = sheet,
                searchFocus = if (sheet == Sheet.Search) true else it.searchFocus,
            )
        }
    }

    fun replaceSheet(sheet: Sheet) {
        _state.update { it.copy(sheet = sheet) }
    }

    fun closeSheet() {
        val previous = if (sheetStack.isEmpty()) Sheet.None else sheetStack.removeLast()
        _state.update { it.copy(sheet = previous) }
    }

    /** Leaves every sheet at once, for a jump from a sheet to the reading. */
    fun closeAllSheets() {
        sheetStack.clear()
        _state.update { it.copy(sheet = Sheet.None, returnSheet = null) }
    }

    /**
     * The phone's Back, from the reading to the sheet that opened it. Search
     * returns to its results but does not take the keyboard, because the
     * reader left the field and came back to the page (owner decision, 0.8).
     */
    fun returnToSheet() {
        val target = _state.value.returnSheet ?: return
        _state.update {
            it.copy(
                sheet = target,
                returnSheet = null,
                searchFocus = if (target == Sheet.Search) false else it.searchFocus,
            )
        }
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
                // The filled bookmark is the cue; a sentence on top of it was
                // a second confirmation of the same act (owner decision, 1.1).
                _state.update {
                    it.copy(saved = graph.fast.saved().map { saved -> saved.toString() })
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
                    snackbar = null,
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
                it.copy(
                    search = it.search.copy(
                        collections = emptyList(),
                        books = emptyList(),
                        chapters = emptyList(),
                        results = emptyList(),
                        jumps = emptyList(),
                        failed = false,
                        ran = false,
                        arabicQuery = false,
                        latinQuery = false,
                    )
                )
            }
            return
        }
        searchJob = viewModelScope.launch {
            delay(60)
            try {
                when (val query = SearchQuery.parse(text)) {
                    SearchQuery.Empty -> _state.update {
                        it.copy(search = it.search.copy(results = emptyList(), jumps = emptyList(), ran = true))
                    }
                    is SearchQuery.NumberJump -> {
                        val jumps = withContext(Dispatchers.IO) { graph.search.jump(query.base, query.suffix) }
                        _state.update {
                            it.copy(
                                search = it.search.copy(
                                    jumps = jumps,
                                    results = emptyList(),
                                    collections = emptyList(),
                                    books = emptyList(),
                                    chapters = emptyList(),
                                    failed = false,
                                    ran = true,
                                )
                            )
                        }
                    }
                    is SearchQuery.ReferenceJump -> {
                        val hit = withContext(Dispatchers.IO) { graph.search.resolve(query.reference) }
                        _state.update {
                            it.copy(
                                search = it.search.copy(
                                    jumps = listOfNotNull(hit),
                                    results = emptyList(),
                                    collections = emptyList(),
                                    books = emptyList(),
                                    chapters = emptyList(),
                                    failed = false,
                                    ran = true,
                                )
                            )
                        }
                    }
                    is SearchQuery.Text -> {
                        val filter = _state.value.search.filter
                        val lib = library()
                        val hits: List<SearchHit> = withContext(Dispatchers.IO) {
                            graph.search.search(query, filter, limit = 100)
                        }
                        val books = titleMatches(
                            lib.indexedBooks.filter { filter == null || it.first.collection == filter },
                            text,
                        )
                        val chapters = titleMatches(
                            lib.indexedChapters.filter { filter == null || it.first.collection == filter },
                            text,
                        )
                        val collections = collectionsMatching(text).filter { filter == null || it == filter }
                        val arabic = SearchQuery.arabicTerms(query.terms).isNotEmpty()
                        val latin = SearchQuery.latinTerms(query.terms).isNotEmpty()
                        _state.update {
                            it.copy(
                                search = it.search.copy(
                                    collections = collections,
                                    books = books,
                                    chapters = chapters,
                                    results = hits,
                                    jumps = emptyList(),
                                    failed = false,
                                    ran = true,
                                    arabicQuery = arabic,
                                    latinQuery = latin,
                                    bookTitles = lib.bookTitles,
                                )
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Log.e(ContentDatabase.TAG, "the search could not be finished", e)
                _state.update { it.copy(search = it.search.copy(failed = true, ran = true)) }
            }
        }
    }

    private fun collectionsMatching(text: String): List<Collection> {
        val words = Normalize.words(text)
        if (words.isEmpty()) return emptyList()
        return Collection.entries.filter { collection ->
            val title = Normalize.words(
                app.getString(if (collection == Collection.Bukhari) R.string.collection_bukhari else R.string.collection_muslim) +
                    " " + app.getString(
                    if (collection == Collection.Bukhari) R.string.collection_bukhari_short else R.string.collection_muslim_short
                )
            )
            words.all { term -> title.any { it.text.startsWith(term.text) } }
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

    fun setKeepScreenOn(value: Boolean) = writePreference {
        prefs.setKeepScreenOn(value)
        graph.fast.setKeepScreenOn(value)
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

    /** The chapter the reader stands in, by its book and its id. */
    fun currentPlace(): ChapterPlace? = _state.value.chapter?.place

    /** Opens the first narration of a chapter, from Contents or Search. */
    fun openChapter(chapter: Chapter) {
        viewModelScope.launch {
            try {
                val first = withContext(Dispatchers.IO) {
                    graph.reading.hadithAt(chapter.sort) ?: graph.reading.firstOf(chapter.collection, chapter.bookNumber)
                }
                if (first != null) open(first.reference) else snackbar(app.getString(R.string.reading_trouble))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Log.e(ContentDatabase.TAG, "the chapter could not be opened", e)
                snackbar(app.getString(R.string.reading_trouble))
            }
        }
    }

    /** Opens the first narration of a collection, a book, or a chapter. */
    fun openFirst(collection: Collection, book: Int? = null, chapter: Chapter? = null) {
        viewModelScope.launch {
            try {
                val first = withContext(Dispatchers.IO) {
                    when {
                        chapter != null -> graph.reading.hadithAt(chapter.sort)
                            ?: graph.reading.firstOf(collection, chapter.bookNumber)
                        book != null -> graph.reading.firstOf(collection, book)
                        else -> graph.reading.firstOf(collection)
                    }
                }
                if (first != null) open(first.reference) else snackbar(app.getString(R.string.reading_trouble))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Log.e(ContentDatabase.TAG, "the first hadith could not be opened", e)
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

    /** Opens Contents on the reader's own collection, with the current book and chapter marked. */
    fun loadBrowse() {
        val current = _state.value
        val tab = if (current.collection == Collection.Muslim) BrowseTab.Muslim else BrowseTab.Bukhari
        _state.update {
            it.copy(
                browse = it.browse.copy(
                    tab = tab,
                    collection = current.collection,
                    book = null,
                    books = emptyList(),
                    chapters = emptyList(),
                    current = current.chapter?.place,
                    currentReference = current.hadith?.reference,
                    currentBookTitle = current.book?.titleEn.orEmpty(),
                    historyLoading = false,
                    booksLoading = true,
                )
            )
        }
        loadBrowseData(current.collection)
    }

    /** Switches Contents to one of its four doors. */
    fun browseTab(tab: BrowseTab) {
        when (tab) {
            BrowseTab.LastRead -> {
                browseJob?.cancel()
                _state.update {
                    it.copy(browse = it.browse.copy(tab = tab, book = null, historyLoading = true))
                }
                loadHistory()
            }
            BrowseTab.Saved -> {
                browseJob?.cancel()
                _state.update { it.copy(browse = it.browse.copy(tab = tab, book = null)) }
                loadSaved()
            }
            BrowseTab.Bukhari, BrowseTab.Muslim -> {
                val collection = tab.collection ?: return
                _state.update {
                    it.copy(browse = it.browse.copy(tab = tab, collection = collection, book = null, books = emptyList(), chapters = emptyList(), booksLoading = true))
                }
                loadBrowseData(collection)
            }
        }
    }

    fun browseBook(book: Int?) {
        _state.update { it.copy(browse = it.browse.copy(book = book)) }
    }

    fun browseBack() {
        _state.update { current ->
            if (current.browse.book == null) current
            else current.copy(browse = current.browse.copy(book = null))
        }
    }

    /** The reader's last places, newest first. Missing references are skipped. */
    fun loadHistory() {
        historyJob?.cancel()
        historyJob = viewModelScope.launch {
            try {
                val (titles, hadiths) = withContext(Dispatchers.IO) {
                    val books = Collection.entries.flatMap { graph.reading.books(it) }
                    val titles = books.associate { it.collection.id + ":" + it.number to it.titleEn }
                    val refs = graph.fast.history()
                    titles to refs.mapNotNull { graph.search.resolve(it) }
                }
                _state.update { current ->
                    if (current.browse.tab != BrowseTab.LastRead) return@update current
                    current.copy(
                        browse = current.browse.copy(
                            history = hadiths,
                            historyLoading = false,
                            bookTitles = titles,
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Log.e(ContentDatabase.TAG, "the last read list could not be read", e)
                _state.update { it.copy(browse = it.browse.copy(historyLoading = false)) }
            }
        }
    }

    private fun loadBrowseData(collection: Collection) {
        browseJob?.cancel()
        browseJob = viewModelScope.launch {
            try {
                val (books, chapters, titles) = withContext(Dispatchers.IO) {
                    val allBooks = Collection.entries.flatMap { graph.reading.books(it) }
                    Triple(
                        allBooks.filter { it.collection == collection },
                        graph.reading.chapters(collection),
                        allBooks.associate { it.collection.id + ":" + it.number to it.titleEn },
                    )
                }
                val current = _state.value
                val place = if (current.collection == collection) current.chapter?.place else null
                _state.update { latest ->
                    latest.copy(
                        browse = latest.browse.copy(
                            collection = collection,
                            books = books,
                            chapters = chapters,
                            bookTitles = titles,
                            booksLoading = false,
                            current = place,
                            currentReference = latest.browse.currentReference,
                            currentBookTitle = latest.browse.currentBookTitle,
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Log.e(ContentDatabase.TAG, "browse could not be read", e)
                _state.update { it.copy(browse = it.browse.copy(booksLoading = false)) }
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
    }
}
