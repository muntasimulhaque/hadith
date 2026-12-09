package io.github.muntasimulhaque.hadith.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.net.toUri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.muntasimulhaque.hadith.MainViewModel
import io.github.muntasimulhaque.hadith.R
import io.github.muntasimulhaque.hadith.Sheet
import io.github.muntasimulhaque.hadith.core.Collection
import io.github.muntasimulhaque.hadith.core.ReadingItem
import io.github.muntasimulhaque.hadith.data.ContentState
import io.github.muntasimulhaque.hadith.feature.browse.BrowseSheet
import io.github.muntasimulhaque.hadith.feature.browse.BrowseStrings
import io.github.muntasimulhaque.hadith.feature.browse.SavedSheet
import io.github.muntasimulhaque.hadith.feature.reading.ContentProblem
import io.github.muntasimulhaque.hadith.feature.reading.FirstPaint
import io.github.muntasimulhaque.hadith.feature.reading.HadithCard
import io.github.muntasimulhaque.hadith.feature.reading.ReadingScreen
import io.github.muntasimulhaque.hadith.feature.search.SearchSheet
import io.github.muntasimulhaque.hadith.feature.search.SearchStrings
import io.github.muntasimulhaque.hadith.feature.settings.AboutSheet
import io.github.muntasimulhaque.hadith.feature.settings.PrivacySheet
import io.github.muntasimulhaque.hadith.feature.settings.SettingsSheet
import io.github.muntasimulhaque.hadith.feature.settings.SettingsStrings
import io.github.muntasimulhaque.hadith.ui.kit.AppSheet
import io.github.muntasimulhaque.hadith.ui.kit.TextButton
import io.github.muntasimulhaque.hadith.ui.theme.HadithTheme
import io.github.muntasimulhaque.hadith.ui.theme.LocalPalette
import io.github.muntasimulhaque.hadith.ui.theme.Space
import io.github.muntasimulhaque.hadith.ui.theme.uiLabel
import io.github.muntasimulhaque.hadith.ui.theme.uiTitle
import io.github.muntasimulhaque.hadith.feature.browse.R as BrowseR
import io.github.muntasimulhaque.hadith.feature.reading.R as ReadingR
import io.github.muntasimulhaque.hadith.feature.search.R as SearchR
import io.github.muntasimulhaque.hadith.feature.settings.R as SettingsR

@Composable
fun App(model: MainViewModel) {
    val state by model.state.collectAsStateWithLifecycle()
    // The system's own night follows the system switch as it changes, which
    // a value read once in the view model cannot do (owner decision, 0.3).
    val dark = when (state.theme) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    HadithTheme(dark = dark) {
        Box(Modifier.fillMaxSize().background(LocalPalette.current.background)) {
            when (val content = state.content) {
                is ContentState.Loading -> FirstPaint(
                    title = stringResource(R.string.first_paint_title),
                    subtitle = stringResource(R.string.first_paint_subtitle),
                    preparing = stringResource(R.string.first_paint_preparing),
                )
                is ContentState.Failed -> ContentProblem(storage = content.storage, onRetry = model::prepare)
                is ContentState.Ready -> Reading(model)
            }
            state.snackbar?.let { text -> Snackbar(text) { model.snackbar(null) } }
        }
    }
}

@Composable
private fun Reading(model: MainViewModel) {
    val state by model.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val title = stringResource(
        if (state.collection == Collection.Bukhari) ReadingR.string.collection_bukhari
        else ReadingR.string.collection_muslim
    )
    val copied = stringResource(ReadingR.string.copied)
    val shareUnavailable = stringResource(ReadingR.string.share_unavailable)
    val feedbackUnavailable = stringResource(R.string.feedback_unavailable)
    // The chapter at the head of the window, and how far into its book the
    // reader stands (owner decision, 0.3).
    val firstEntryIndex = state.items.indexOfFirst { it is ReadingItem.Entry }
    val subtitle = if (firstEntryIndex > 0) {
        state.items.subList(0, firstEntryIndex)
            .filterIsInstance<ReadingItem.Heading>()
            .lastOrNull()?.chapter?.let { it.titleEn.ifBlank { it.titleAr } } ?: ""
    } else {
        ""
    }
    val cue = state.position?.let { position ->
        stringResource(ReadingR.string.reading_position_cue, position.inBook, position.book.hadithCount)
    }

    ReadingScreen(
        items = state.items,
        title = title,
        subtitle = subtitle,
        cue = cue,
        translation = state.english,
        step = state.step,
        saved = state.saved.toSet(),
        cardLabel = stringResource(ReadingR.string.card_actions),
        searchDescription = stringResource(ReadingR.string.reading_search),
        settingsDescription = stringResource(ReadingR.string.reading_settings),
        browseDescription = stringResource(ReadingR.string.reading_browse),
        listState = listState,
        onBrowse = { model.loadBrowse(); model.sheet(Sheet.Browse) },
        onSearch = { model.sheet(Sheet.Search) },
        onSettings = { model.sheet(Sheet.Settings) },
        onOpenCard = { model.openCard(it.hadith.reference) },
        onScrolled = { model.scrolled(it) },
    )

    // A programmatic move lands the item under the bar, not behind it: the
    // list's top inset is given back as a negative offset.
    val topInset = with(androidx.compose.ui.platform.LocalDensity.current) {
        (io.github.muntasimulhaque.hadith.ui.theme.Space.bar + io.github.muntasimulhaque.hadith.ui.theme.Space.page).roundToPx()
    }
    LaunchedEffect(state.scrollTo) {
        val target = state.scrollTo
        if (target != null) {
            // Open on the head that stands over the hadith, book or chapter.
            // At the very top of the list there is no inset to give back: the
            // head would open cropped behind the bar (owner decision, 0.3).
            val before = state.items.getOrNull(target - 1)
            val withHead = if (target > 0 && (before is ReadingItem.Heading || before is ReadingItem.BookHead)) target - 1 else target
            val offset = if (withHead == 0) 0 else -topInset
            listState.scrollToItem(withHead.coerceIn(0, (state.items.size - 1).coerceAtLeast(0)), offset)
            model.scrollHandled()
        }
    }

    when (val sheet = state.sheet) {
        Sheet.None -> Unit
        is Sheet.Card -> {
            val hadith = state.cardHadith?.takeIf { it.reference == sheet.reference }
            if (hadith != null) {
                HadithCard(
                    hadith = hadith,
                    collectionTitle = stringResource(
                        if (hadith.reference.collection == Collection.Bukhari) ReadingR.string.collection_bukhari
                        else ReadingR.string.collection_muslim
                    ),
                    saved = sheet.reference.toString() in state.saved,
                    onDismiss = model::closeSheet,
                    onCopy = {
                        if (copyToClipboard(context, shareText(hadith, state.english, context))) {
                            model.snackbar(copied)
                        }
                        model.closeSheet()
                    },
                    onShare = {
                        share(context, shareText(hadith, state.english, context)) {
                            model.snackbar(shareUnavailable)
                        }
                        model.closeSheet()
                    },
                    onSave = { model.toggleSaved(sheet.reference) },
                    titleFormat = stringResource(ReadingR.string.card_title),
                    inBookFormat = stringResource(ReadingR.string.card_in_book),
                    copyLabel = stringResource(ReadingR.string.action_copy),
                    shareLabel = stringResource(ReadingR.string.action_share),
                    saveLabel = stringResource(ReadingR.string.action_save),
                    removeLabel = stringResource(ReadingR.string.action_remove),
                    gradeLabel = stringResource(ReadingR.string.card_grade),
                    gradeSahih = stringResource(ReadingR.string.grade_sahih),
                    step = state.step,
                )
            }
        }
        Sheet.Search -> SearchSheet(
            ui = state.search.copy(step = state.step, translation = state.english),
            strings = SearchStrings(
                title = stringResource(SearchR.string.search_sheet_name),
                hint = stringResource(SearchR.string.search_hint),
                clear = stringResource(SearchR.string.search_clear),
                filterAll = stringResource(SearchR.string.search_filter_all),
                bukhari = stringResource(SearchR.string.collection_bukhari),
                muslim = stringResource(SearchR.string.collection_muslim),
                emptyTitle = stringResource(SearchR.string.search_empty_title),
                emptyBody = stringResource(SearchR.string.search_empty_body),
                searching = stringResource(SearchR.string.search_searching),
                noMatches = stringResource(SearchR.string.search_no_matches),
                noMatchHint = stringResource(SearchR.string.search_no_match_hint),
                failed = stringResource(SearchR.string.search_failed),
                failedBody = stringResource(SearchR.string.search_failed_body),
                retry = stringResource(SearchR.string.search_retry),
                goTo = stringResource(SearchR.string.search_go_to),
            ),
            onQuery = model::search,
            onFilter = model::searchFilter,
            onOpen = { model.closeSheet(); model.open(it, scroll = true) },
            onRetry = { model.search(state.search.query) },
            onDismiss = model::closeSheet,
        )
        Sheet.Browse -> BrowseSheet(
            ui = state.browse.copy(
                collection = state.collection,
                savedCount = state.saved.size,
                step = state.step,
                current = model.currentPlace(),
            ),
            strings = browseStrings(),
            onCollection = { model.toggleCollection(it) },
            onFilter = model::browseFilter,
            onOpenSaved = { model.sheet(Sheet.Saved) },
            onOpenChapter = { chapter -> model.openChapter(chapter) },
            onDismiss = model::closeSheet,
        )
        Sheet.Saved -> SavedSheet(
            hadiths = state.savedHadiths,
            strings = browseStrings(),
            collectionTitles = mapOf(
                Collection.Bukhari to stringResource(ReadingR.string.collection_bukhari),
                Collection.Muslim to stringResource(ReadingR.string.collection_muslim),
            ),
            translation = state.english,
            step = state.step,
            onOpen = { model.closeSheet(); model.open(it, scroll = true) },
            onRemove = { model.toggleSaved(it) },
            onDismiss = model::closeSheet,
        )
        Sheet.Settings -> SettingsSheet(
            ui = state.settings.copy(
                theme = state.theme,
                step = state.step,
                english = state.english,
                dailyEnabled = state.daily,
                dailyMinute = state.dailyMinute,
                version = state.version,
            ),
            strings = settingsStrings(),
            onTheme = model::setTheme,
            onStep = model::setStep,
            onEnglish = model::setEnglish,
            onDaily = model::setDaily,
            onMinute = model::setDailyMinute,
            onTime = { model.sheet(Sheet.DailyHour) },
            onAbout = { model.sheet(Sheet.About) },
            onPrivacy = { model.sheet(Sheet.Privacy) },
            onFeedback = { feedback(context, state.version) { model.snackbar(feedbackUnavailable) } },
            onDismiss = model::closeSheet,
        )
        Sheet.About -> AboutSheet(
            ui = state.settings.copy(version = state.version),
            strings = settingsStrings(),
            onDismiss = model::closeSheet,
        )
        Sheet.Privacy -> PrivacySheet(settingsStrings(), model::closeSheet)
        Sheet.DailyOffer -> DailyOffer(model)
        Sheet.DailyHour -> AppSheet(
            title = stringResource(SettingsR.string.settings_title_daily_picker),
            onDismiss = model::closeSheet,
        ) {
            Text(stringResource(SettingsR.string.settings_daily_picker_around), style = uiLabel(), color = LocalPalette.current.muted)
            HourPicker(state.dailyMinute) { model.setDailyMinute(it) }
        }
    }
}

@Composable
private fun DailyOffer(model: MainViewModel) {
    val context = LocalContext.current
    val denied = stringResource(R.string.permission_notifications_denied)
    AppSheet(title = stringResource(ReadingR.string.daily_offer_sheet_name), onDismiss = model::declineOffer) {
        Text(stringResource(ReadingR.string.daily_offer_title), style = uiTitle(), color = LocalPalette.current.ink)
        Text(
            stringResource(ReadingR.string.daily_offer_body),
            style = uiLabel(),
            color = LocalPalette.current.muted,
            modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
        )
        val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                model.setDaily(true)
                model.sheet(Sheet.DailyHour)
            } else {
                model.snackbar(denied)
                model.closeSheet()
            }
        }
        Row(Modifier.padding(bottom = 24.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TextButton(stringResource(ReadingR.string.daily_offer_on), onClick = {
                model.markOfferMade()
                val needed = Build.VERSION.SDK_INT >= 33 &&
                    context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
                    android.content.pm.PackageManager.PERMISSION_GRANTED
                if (needed) {
                    permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    model.setDaily(true)
                    model.sheet(Sheet.DailyHour)
                }
            })
            TextButton(stringResource(ReadingR.string.daily_offer_not_now), onClick = { model.declineOffer() })
        }
    }
}

@Composable
private fun HourPicker(minute: Int, onPick: (Int) -> Unit) {
    val palette = LocalPalette.current
    val hour = minute / 60
    Column(Modifier.padding(top = 12.dp, bottom = 24.dp)) {
        for (row in 0 until 4) {
            Row(Modifier.fillMaxWidth()) {
                for (column in 0 until 6) {
                    val h = row * 6 + column
                    val chosen = h == hour
                    val label = ((h + 11) % 12 + 1).toString() + (if (h < 12) " AM" else " PM")
                    Box(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .padding(3.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (chosen) palette.ink else palette.background)
                            .selectable(selected = chosen, role = Role.RadioButton) { onPick(h * 60) }
                            .semantics { contentDescription = label }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label,
                            style = uiLabel(),
                            color = if (chosen) palette.background else palette.ink,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Snackbar(text: String, onDone: () -> Unit) {
    val palette = LocalPalette.current
    LaunchedEffect(text) {
        kotlinx.coroutines.delay(2200)
        onDone()
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Box(
            Modifier
                .navigationBarsPadding()
                .padding(bottom = 28.dp)
                .background(palette.ink, RoundedCornerShape(Space.buttonCorner))
                // Merged, so the live region itself carries the words:
                // TalkBack announces a merged live region, not its parent (0.3).
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
                .padding(horizontal = 18.dp, vertical = 12.dp),
        ) {
            Text(text, style = uiLabel(), color = palette.background)
        }
    }
}

@Composable
private fun browseStrings(): BrowseStrings = BrowseStrings(
    title = stringResource(BrowseR.string.browse_sheet_name),
    bukhari = stringResource(SearchR.string.collection_bukhari),
    muslim = stringResource(SearchR.string.collection_muslim),
    saved = stringResource(BrowseR.string.browse_section_saved),
    filterHint = stringResource(BrowseR.string.browse_filter_hint),
    bookHead = stringResource(BrowseR.string.browse_book_head),
    emptyFilter = stringResource(BrowseR.string.browse_empty_filter),
    emptyFilterBody = stringResource(BrowseR.string.browse_empty_filter_body),
    savedTitle = stringResource(BrowseR.string.saved_sheet_name),
    savedEmptyTitle = stringResource(BrowseR.string.saved_empty_title),
    savedEmptyBody = stringResource(BrowseR.string.saved_empty_body),
    savedRemoved = stringResource(BrowseR.string.saved_removed),
    remove = stringResource(BrowseR.string.action_remove),
)

@Composable
private fun settingsStrings(): SettingsStrings = SettingsStrings(
    title = stringResource(SettingsR.string.settings_title),
    system = stringResource(SettingsR.string.settings_theme_system),
    english = stringResource(SettingsR.string.settings_translation_english),
    appearance = stringResource(SettingsR.string.settings_title_appearance),
    light = stringResource(SettingsR.string.settings_theme_light),
    dark = stringResource(SettingsR.string.settings_theme_dark),
    text = stringResource(SettingsR.string.settings_title_text),
    previewArabic = stringResource(SettingsR.string.preview_arabic),
    previewEnglish = stringResource(SettingsR.string.preview_english),
    translations = stringResource(SettingsR.string.settings_title_translations),
    translationShow = stringResource(SettingsR.string.settings_translation_show),
    translationEnglish = stringResource(SettingsR.string.settings_translation_english),
    daily = stringResource(SettingsR.string.settings_title_daily),
    dailyOn = stringResource(SettingsR.string.settings_daily_subtitle_on),
    dailyOff = stringResource(SettingsR.string.settings_daily_off),
    dailyBlocked = stringResource(SettingsR.string.settings_daily_blocked),
    dailyTime = stringResource(SettingsR.string.settings_title_daily_time),
    hourTitle = stringResource(SettingsR.string.settings_title_daily_picker),
    hourLabel = stringResource(SettingsR.string.settings_daily_picker_hour),
    hourAround = stringResource(SettingsR.string.settings_daily_picker_around),
    cancel = stringResource(SettingsR.string.settings_cancel),
    set = stringResource(SettingsR.string.settings_set),
    about = stringResource(SettingsR.string.settings_title_about),
    versionLabel = stringResource(SettingsR.string.settings_version),
    credits = stringResource(SettingsR.string.settings_title_credits),
    privacy = stringResource(SettingsR.string.settings_title_privacy),
    feedback = stringResource(SettingsR.string.about_feedback),
    aboutBody = stringResource(SettingsR.string.about_body),
    aboutSource = stringResource(SettingsR.string.about_content_source),
    aboutFonts = stringResource(SettingsR.string.about_fonts),
    aboutLicense = stringResource(SettingsR.string.about_version_license),
    privacyBody = stringResource(SettingsR.string.privacy_body),
    close = stringResource(SettingsR.string.action_close),
)

private fun copyToClipboard(context: Context, text: String): Boolean {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return false
    clipboard.setPrimaryClip(ClipData.newPlainText("hadith", text))
    return true
}

private fun share(context: Context, text: String, unavailable: () -> Unit) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    val chooser = Intent.createChooser(intent, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(chooser)
    } catch (e: android.content.ActivityNotFoundException) {
        unavailable()
    }
}

private fun feedback(context: Context, version: String, unavailable: () -> Unit) {
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = "mailto:muntasim.haque@gmail.com".toUri()
        putExtra(Intent.EXTRA_SUBJECT, "Feedback on the Hadith app (" + version + ")")
    }
    try {
        context.startActivity(intent)
    } catch (e: android.content.ActivityNotFoundException) {
        unavailable()
    }
}

private fun shareText(hadith: io.github.muntasimulhaque.hadith.core.Hadith, english: Boolean, context: Context): String {
    val collection = context.getString(
        if (hadith.reference.collection == Collection.Bukhari) ReadingR.string.collection_bukhari
        else ReadingR.string.collection_muslim
    )
    val head = hadith.arabic
    val body = if (english && hadith.english.isNotBlank()) "\n\n" + hadith.english else ""
    return head + body + "\n\n" + collection + " " + hadith.reference.number +
        " (" + context.getString(ReadingR.string.card_in_book)
            .replace("%1\$d", hadith.bookNumber.toString())
            .replace("%2\$d", hadith.inBookNumber.toString()) + ")"
}
