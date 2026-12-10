package io.github.muntasimulhaque.hadith.ui

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.muntasimulhaque.hadith.MainViewModel
import io.github.muntasimulhaque.hadith.R
import io.github.muntasimulhaque.hadith.Sheet
import io.github.muntasimulhaque.hadith.core.Collection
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
import io.github.muntasimulhaque.hadith.ui.theme.uiLabelMedium
import io.github.muntasimulhaque.hadith.ui.theme.uiMuted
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
        SystemBars(dark)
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
            state.snackbar?.let { text ->
                Snackbar(
                    text = text,
                    actionLabel = if (state.snackbarUndo != null) stringResource(R.string.action_undo) else null,
                    onAction = { model.undoRemove() },
                ) { model.snackbar(null) }
            }
        }
    }
}

@Composable
private fun SystemBars(dark: Boolean) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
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
    val notificationsDenied = stringResource(R.string.permission_notifications_denied)
    val place = state.place
    val saved = remember(state.saved) { state.saved.toSet() }
    val subtitle = place?.chapterTitle.orEmpty()
    val cue = place?.let { reader ->
        reader.book?.let { book ->
            stringResource(ReadingR.string.reading_position_cue_short, reader.inBook, book.hadithCount)
        }
    }
    val cueDescription = place?.let { reader ->
        reader.book?.let { book ->
            stringResource(ReadingR.string.reading_position_cue, reader.inBook, book.hadithCount)
        }
    }
    val progress = place?.fraction

    val dailyPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && model.canNotify()) {
            model.setDaily(true)
            model.pushSheet(Sheet.DailyHour)
        } else {
            model.snackbar(notificationsDenied)
            model.refreshDailyStatus()
        }
    }
    val enableDaily: () -> Unit = {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            dailyPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else if (!model.canNotify()) {
            model.snackbar(notificationsDenied)
            model.refreshDailyStatus()
        } else {
            model.setDaily(true)
            model.pushSheet(Sheet.DailyHour)
        }
    }

    ReadingScreen(
        items = state.items,
        title = title,
        subtitle = subtitle,
        cue = cue,
        cueDescription = cueDescription,
        progress = progress,
        translation = state.english,
        step = state.step,
        saved = saved,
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

    val topInset = with(androidx.compose.ui.platform.LocalDensity.current) {
        (Space.bar + Space.page).roundToPx()
    }
    LaunchedEffect(state.scrollTo) {
        val target = state.scrollTo
        if (target != null) {
            // Open on the head that stands over the hadith, book or chapter.
            // At the very top of the list there is no inset to give back: the
            // head would open cropped behind the bar (owner decision, 0.3).
            val before = state.items.getOrNull(target - 1)
            val withHead = if (target > 0 && (before is io.github.muntasimulhaque.hadith.core.ReadingItem.Heading ||
                    before is io.github.muntasimulhaque.hadith.core.ReadingItem.BookHead)
            ) target - 1 else target
            val index = withHead.coerceIn(0, (state.items.size - 1).coerceAtLeast(0))
            if (index <= 1) {
                listState.scrollToItem(0, 0)
            } else {
                listState.scrollToItem(index, -topInset)
            }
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
                    onSave = {
                        model.toggleSaved(sheet.reference)
                        model.closeSheet()
                    },
                    titleFormat = stringResource(ReadingR.string.card_title),
                    whereFormat = stringResource(ReadingR.string.card_where),
                    inBookFormat = stringResource(ReadingR.string.card_in_book),
                    copyLabel = stringResource(ReadingR.string.action_copy),
                    shareLabel = stringResource(ReadingR.string.action_share),
                    saveLabel = stringResource(ReadingR.string.action_save),
                    removeLabel = stringResource(ReadingR.string.action_remove),
                    gradeLabel = stringResource(ReadingR.string.card_grade),
                    gradeSahih = stringResource(ReadingR.string.grade_sahih),
                    closeLabel = stringResource(R.string.action_close),
                )
            }
        }
        Sheet.Search -> SearchSheet(
            ui = state.search.copy(step = state.step, translation = state.english),
            strings = SearchStrings(
                title = stringResource(SearchR.string.search_sheet_name),
                hint = stringResource(SearchR.string.search_hint),
                clear = stringResource(SearchR.string.search_clear),
                close = stringResource(R.string.action_close),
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
            onOpen = { model.closeAllSheets(); model.open(it, scroll = true) },
            onRetry = { model.search(state.search.query) },
            onDismiss = model::closeSheet,
        )
        Sheet.Browse -> BrowseSheet(
            ui = state.browse.copy(
                collection = state.browse.collection,
                savedCount = state.saved.size,
                step = state.step,
                current = model.currentPlace(),
            ),
            strings = browseStrings(),
            onCollection = { model.toggleCollection(it) },
            onFilter = model::browseFilter,
            onOpenSaved = { model.loadSaved(); model.pushSheet(Sheet.Saved) },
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
            undoVisible = state.snackbarUndo != null,
            undoLabel = stringResource(R.string.action_undo),
            onUndo = model::undoRemove,
            onOpen = { model.closeAllSheets(); model.open(it, scroll = true) },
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
                dailyBlocked = state.dailyBlocked,
                version = state.version,
            ),
            strings = settingsStrings(),
            onTheme = model::setTheme,
            onStep = model::setStep,
            onEnglish = model::setEnglish,
            onDaily = { enabled -> if (enabled) enableDaily() else model.setDaily(false) },
            onTime = { model.pushSheet(Sheet.DailyHour) },
            onNotifications = { openNotificationSettings(context) { model.snackbar(feedbackUnavailable) } },
            onAbout = { model.pushSheet(Sheet.About) },
            onPrivacy = { model.pushSheet(Sheet.Privacy) },
            onFeedback = { feedback(context, state.version) { model.snackbar(feedbackUnavailable) } },
            onDismiss = model::closeSheet,
        )
        Sheet.About -> AboutSheet(
            ui = state.settings.copy(version = state.version),
            strings = settingsStrings(),
            onDismiss = model::closeSheet,
        )
        Sheet.Privacy -> PrivacySheet(settingsStrings(), model::closeSheet)
        Sheet.DailyOffer -> DailyOffer(model, notificationsDenied)
        Sheet.DailyHour -> AppSheet(
            title = stringResource(SettingsR.string.settings_title_daily_picker),
            onDismiss = model::closeSheet,
            closeDescription = stringResource(R.string.action_close),
            scroll = true,
        ) {
            Text(stringResource(SettingsR.string.settings_daily_picker_around), style = uiLabel(), color = LocalPalette.current.muted)
            HourPicker(state.dailyMinute) { model.setDailyMinute(it) }
        }
    }
}

@Composable
private fun DailyOffer(model: MainViewModel, denied: String) {
    val context = LocalContext.current
    AppSheet(
        title = stringResource(ReadingR.string.daily_offer_sheet_name),
        onDismiss = model::declineOffer,
        closeDescription = stringResource(R.string.action_close),
        scroll = true,
    ) {
        Text(stringResource(ReadingR.string.daily_offer_title), style = uiTitle(), color = LocalPalette.current.ink)
        Text(
            stringResource(ReadingR.string.daily_offer_body),
            style = uiLabel(),
            color = LocalPalette.current.muted,
            modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
        )
        val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted && model.canNotify()) {
                model.setDaily(true)
                model.replaceSheet(Sheet.DailyHour)
            } else {
                model.snackbar(denied)
                model.refreshDailyStatus()
                model.closeSheet()
            }
        }
        Row(Modifier.padding(bottom = 24.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TextButton(stringResource(ReadingR.string.daily_offer_on), onClick = {
                model.markOfferMade()
                val needed = Build.VERSION.SDK_INT >= 33 &&
                    context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
                    PackageManager.PERMISSION_GRANTED
                if (needed) {
                    permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else if (!model.canNotify()) {
                    model.snackbar(denied)
                    model.refreshDailyStatus()
                    model.closeSheet()
                } else {
                    model.setDaily(true)
                    model.replaceSheet(Sheet.DailyHour)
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
        for (row in 0 until 8) {
            Row(Modifier.fillMaxWidth()) {
                for (column in 0 until 3) {
                    val h = row * 3 + column
                    val chosen = h == hour
                    val label = ((h + 11) % 12 + 1).toString() + (if (h < 12) " AM" else " PM")
                    Box(
                        Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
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
private fun Snackbar(
    text: String,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
    onDone: () -> Unit,
) {
    val palette = LocalPalette.current
    LaunchedEffect(text, actionLabel) {
        kotlinx.coroutines.delay(if (actionLabel != null) 4000 else 2200)
        onDone()
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Row(
            Modifier
                .navigationBarsPadding()
                .padding(bottom = 28.dp, start = 24.dp, end = 24.dp)
                .widthIn(max = 420.dp)
                .background(palette.ink, RoundedCornerShape(Space.buttonCorner))
                .padding(start = 18.dp, end = if (actionLabel != null) 8.dp else 18.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text,
                style = uiLabel(),
                color = palette.background,
                modifier = Modifier.weight(1f).padding(vertical = 4.dp).semantics { liveRegion = LiveRegionMode.Polite },
            )
            if (actionLabel != null) {
                Text(
                    actionLabel,
                    style = uiLabelMedium(),
                    color = palette.background,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(Space.buttonCorner))
                        .clickable(role = Role.Button, onClick = onAction)
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                )
            }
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
    clear = stringResource(BrowseR.string.browse_clear),
    close = stringResource(R.string.action_close),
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
    appearance = stringResource(SettingsR.string.settings_title_appearance),
    light = stringResource(SettingsR.string.settings_theme_light),
    dark = stringResource(SettingsR.string.settings_theme_dark),
    text = stringResource(SettingsR.string.settings_title_text),
    textSizeStep = stringResource(SettingsR.string.settings_text_size_step),
    previewArabic = stringResource(SettingsR.string.preview_arabic),
    previewEnglish = stringResource(SettingsR.string.preview_english),
    translations = stringResource(SettingsR.string.settings_title_translations),
    translationShow = stringResource(SettingsR.string.settings_translation_show),
    translationEnglish = stringResource(SettingsR.string.settings_translation_english),
    daily = stringResource(SettingsR.string.settings_title_daily),
    dailyOn = stringResource(SettingsR.string.settings_daily_subtitle_on),
    dailyOff = stringResource(SettingsR.string.settings_daily_off),
    dailyBlocked = stringResource(SettingsR.string.settings_daily_blocked),
    notificationSettings = stringResource(SettingsR.string.settings_notification_settings),
    dailyTime = stringResource(SettingsR.string.settings_title_daily_time),
    about = stringResource(SettingsR.string.settings_title_about),
    versionLabel = stringResource(SettingsR.string.settings_version),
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
    return try {
        val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return false
        clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.app_name), text))
        true
    } catch (e: Throwable) {
        false
    }
}

private fun share(context: Context, text: String, unavailable: () -> Unit) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    val chooser = Intent.createChooser(intent, null)
    if (context !is Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(chooser)
    } catch (e: Throwable) {
        unavailable()
    }
}

private fun feedback(context: Context, version: String, unavailable: () -> Unit) {
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = "mailto:muntasim.haque@gmail.com".toUri()
        putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.feedback_subject, version))
    }
    try {
        context.startActivity(intent)
    } catch (e: Throwable) {
        unavailable()
    }
}

private fun openNotificationSettings(context: Context, unavailable: () -> Unit) {
    val intent = if (Build.VERSION.SDK_INT >= 26) {
        Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName)
        }
    } else {
        Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, ("package:" + context.packageName).toUri())
    }
    try {
        context.startActivity(intent)
    } catch (e: Throwable) {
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
