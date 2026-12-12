package io.github.muntasimulhaque.hadith.ui

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings as AndroidSettings
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.muntasimulhaque.hadith.MainViewModel
import io.github.muntasimulhaque.hadith.R
import io.github.muntasimulhaque.hadith.Sheet
import io.github.muntasimulhaque.hadith.core.Book
import io.github.muntasimulhaque.hadith.core.Collection
import io.github.muntasimulhaque.hadith.core.Hadith
import io.github.muntasimulhaque.hadith.data.ContentState
import io.github.muntasimulhaque.hadith.feature.browse.BrowseSheet
import io.github.muntasimulhaque.hadith.feature.browse.BrowseStrings
import io.github.muntasimulhaque.hadith.feature.reading.ContentProblem
import io.github.muntasimulhaque.hadith.feature.reading.ExplanationSheet
import io.github.muntasimulhaque.hadith.feature.reading.FirstPaint
import io.github.muntasimulhaque.hadith.feature.reading.ReadingScreen
import io.github.muntasimulhaque.hadith.feature.reading.ShareCard
import io.github.muntasimulhaque.hadith.feature.reading.ShareSheet
import io.github.muntasimulhaque.hadith.feature.reading.ShareStrings
import io.github.muntasimulhaque.hadith.feature.search.SearchSheet
import io.github.muntasimulhaque.hadith.feature.search.SearchStrings
import io.github.muntasimulhaque.hadith.feature.settings.AboutSheet
import io.github.muntasimulhaque.hadith.feature.settings.DailySheet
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
import io.github.muntasimulhaque.hadith.ui.theme.uiTitle
import io.github.muntasimulhaque.hadith.feature.browse.R as BrowseR
import io.github.muntasimulhaque.hadith.feature.reading.R as ReadingR
import io.github.muntasimulhaque.hadith.feature.search.R as SearchR
import io.github.muntasimulhaque.hadith.feature.settings.R as SettingsR
import java.io.File

@Composable
fun App(model: MainViewModel) {
    val state by model.state.collectAsStateWithLifecycle()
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
    // The phone's Back is a history, not an exit. A hadith opened from
    // Contents, Search, or Last Read remembers the sheet it came from, and
    // Back returns there before it closes the app (owner decision, 0.8).
    BackHandler(enabled = state.sheet == Sheet.None && state.returnSheet != null) {
        model.returnToSheet()
    }
    val context = LocalContext.current
    val collectionTitle = stringResource(
        if (state.collection == Collection.Bukhari) ReadingR.string.collection_bukhari
        else ReadingR.string.collection_muslim
    )
    val shareUnavailable = stringResource(ReadingR.string.share_unavailable)
    val cardFailed = stringResource(R.string.share_card_failed)
    val feedbackUnavailable = stringResource(R.string.feedback_unavailable)
    val notificationsDenied = stringResource(R.string.permission_notifications_denied)
    val saved = remember(state.saved) { state.saved.toSet() }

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
        pages = state.pages,
        collectionTitle = collectionTitle,
        pageCount = state.pageCount,
        initialPage = state.pageIndex,
        jumpToken = state.jumpToken,
        initialOffset = state.initialOffset,
        offsetSort = state.offsetSort,
        translation = state.english,
        step = state.step,
        saved = saved,
        keepScreenOn = state.keepScreenOn,
        onNeedPage = model::loadPage,
        onSettled = model::settlePage,
        onOffset = model::saveOffset,
        onContents = {
            model.loadBrowse()
            model.sheet(Sheet.Browse)
        },
        onSearch = { model.sheet(Sheet.Search) },
        onSettings = { model.sheet(Sheet.Settings) },
        onSave = { state.hadith?.let { model.toggleSaved(it.reference) } },
        onShare = { if (state.hadith != null) model.sheet(Sheet.Share) },
        onExplanation = { if (state.explanation != null) model.sheet(Sheet.Explanation) },
    )

    when (val sheet = state.sheet) {
        Sheet.None -> Unit
        Sheet.Search -> SearchSheet(
            ui = state.search,
            strings = searchStrings(),
            focusOnOpen = state.searchFocus,
            onQuery = model::search,
            onFilter = model::searchFilter,
            onOpen = { model.open(it) },
            onOpenCollection = { model.openFirst(it) },
            onOpenBook = { model.openFirst(it.collection, it.number) },
            onOpenChapter = { model.openChapter(it) },
            onRetry = { model.search(state.search.query) },
            onDismiss = model::closeSheet,
        )
        Sheet.Browse -> BrowseSheet(
            ui = state.browse,
            strings = browseStrings(),
            saved = state.savedHadiths,
            translation = state.english,
            onTab = model::browseTab,
            onBook = model::browseBook,
            onBack = model::browseBack,
            onOpenChapter = { chapter -> model.openChapter(chapter) },
            onOpen = { model.open(it) },
            onDismiss = model::closeSheet,
        )
        Sheet.Settings -> SettingsSheet(
            ui = state.settings.copy(
                theme = state.theme,
                step = state.step,
                english = state.english,
                keepScreenOn = state.keepScreenOn,
                dailyEnabled = state.daily,
                dailyMinute = state.dailyMinute,
                dailyBlocked = state.dailyBlocked,
                version = state.version,
                previewArabic = state.hadith?.arabic.orEmpty(),
                previewEnglish = state.hadith?.english.orEmpty(),
            ),
            strings = settingsStrings(),
            onTheme = model::setTheme,
            onStep = model::setStep,
            onEnglish = model::setEnglish,
            onKeepScreenOn = model::setKeepScreenOn,
            onDailyPage = { model.pushSheet(Sheet.Daily) },
            onAbout = { model.pushSheet(Sheet.About) },
            onPrivacy = { model.pushSheet(Sheet.Privacy) },
            onFeedback = { feedback(context, state.version) { model.snackbar(feedbackUnavailable) } },
            onDismiss = model::closeSheet,
        )
        Sheet.Daily -> DailySheet(
            ui = state.settings.copy(
                dailyEnabled = state.daily,
                dailyMinute = state.dailyMinute,
                dailyBlocked = state.dailyBlocked,
            ),
            strings = settingsStrings(),
            onDaily = { enabled -> if (enabled) enableDaily() else model.setDaily(false) },
            onTime = { model.pushSheet(Sheet.DailyHour) },
            onNotifications = { openNotificationSettings(context) { model.snackbar(feedbackUnavailable) } },
            onDismiss = model::closeSheet,
        )
        Sheet.Share -> {
            val hadith = state.hadith
            if (hadith != null) {
                val book = state.book
                ShareSheet(
                    hadith = hadith,
                    book = book,
                    strings = shareStrings(),
                    onShareImage = { file ->
                        shareImage(context, file) { model.snackbar(shareUnavailable) }
                        model.closeSheet()
                    },
                    onShareText = {
                        shareText(context, hadith, book) { model.snackbar(shareUnavailable) }
                        model.closeSheet()
                    },
                    onFailed = { model.snackbar(cardFailed) },
                    onDismiss = model::closeSheet,
                )
            }
        }
        Sheet.Explanation -> {
            val explanation = state.explanation
            if (explanation != null) {
                ExplanationSheet(explanation, onDismiss = model::closeSheet)
            }
        }
        Sheet.About -> AboutSheet(
            ui = state.settings.copy(version = state.version),
            strings = settingsStrings(),
            onDismiss = model::closeSheet,
        )
        Sheet.Privacy -> PrivacySheet(settingsStrings(), model::closeSheet)
        Sheet.DailyOffer -> DailyOffer(model, notificationsDenied)
        Sheet.DailyHour -> AppSheet(
            title = null,
            paneTitle = stringResource(SettingsR.string.settings_title_daily_picker),
            onDismiss = model::closeSheet,
            closeDescription = stringResource(R.string.action_close),
            backDescription = stringResource(R.string.action_back),
            onBack = model::closeSheet,
            full = true,
            scroll = true,
        ) {
            Text(
                stringResource(SettingsR.string.settings_daily_picker_around),
                style = uiLabel(),
                color = LocalPalette.current.muted,
            )
            HourPicker(state.dailyMinute) { model.setDailyMinute(it) }
        }
    }
}

@Composable
private fun DailyOffer(model: MainViewModel, denied: String) {
    val context = LocalContext.current
    AppSheet(
        title = null,
        paneTitle = stringResource(ReadingR.string.daily_offer_sheet_name),
        onDismiss = model::declineOffer,
        closeDescription = stringResource(R.string.action_close),
        full = true,
        scroll = true,
    ) {
        Text(stringResource(ReadingR.string.daily_offer_title), style = uiTitle(), color = LocalPalette.current.ink)
        Text(
            stringResource(ReadingR.string.daily_offer_body),
            style = uiLabel(),
            color = LocalPalette.current.muted,
            modifier = Modifier.padding(top = 6.dp, bottom = 12.dp),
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
        Row(Modifier.padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
    Column(Modifier.padding(top = 8.dp, bottom = 16.dp)) {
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
                            .padding(2.dp)
                            .clip(RoundedCornerShape(Space.controlCorner))
                            .background(if (chosen) palette.tealSelected else palette.background)
                            .then(
                                if (chosen) {
                                    Modifier.border(1.dp, palette.teal, RoundedCornerShape(Space.controlCorner))
                                } else {
                                    Modifier
                                },
                            )
                            .selectable(selected = chosen, role = Role.RadioButton) { onPick(h * 60) }
                            .semantics { contentDescription = label }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label,
                            style = uiLabel(),
                            color = if (chosen) palette.teal else palette.ink,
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
                .padding(bottom = 60.dp, start = 20.dp, end = 20.dp)
                .widthIn(max = 420.dp)
                .background(palette.teal, RoundedCornerShape(Space.buttonCorner))
                .padding(start = 16.dp, end = if (actionLabel != null) 4.dp else 16.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text,
                style = uiLabel(),
                color = palette.background,
                modifier = Modifier.weight(1f).padding(vertical = 4.dp).semantics { liveRegion = LiveRegionMode.Polite },
            )
            if (actionLabel != null) {
                Box(
                    Modifier
                        .minimumInteractiveComponentSize()
                        .height(Space.button)
                        .clip(CircleShape)
                        .background(palette.background.copy(alpha = 0.16f))
                        .clickable(role = Role.Button, onClick = onAction)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(actionLabel, style = uiLabelMedium(), color = palette.background)
                }
            }
        }
    }
}

@Composable
private fun browseStrings(): BrowseStrings = BrowseStrings(
    title = stringResource(BrowseR.string.browse_sheet_name),
    bukhari = stringResource(SearchR.string.collection_bukhari),
    muslim = stringResource(SearchR.string.collection_muslim),
    lastRead = stringResource(BrowseR.string.browse_tab_last_read),
    saved = stringResource(BrowseR.string.browse_section_saved),
    close = stringResource(R.string.action_close),
    back = stringResource(BrowseR.string.browse_back),
    emptyTitle = stringResource(BrowseR.string.browse_empty_title),
    emptyBody = stringResource(BrowseR.string.browse_empty_body),
    lastReadEmptyTitle = stringResource(BrowseR.string.last_read_empty_title),
    lastReadEmptyBody = stringResource(BrowseR.string.last_read_empty_body),
    savedEmptyTitle = stringResource(BrowseR.string.saved_empty_title),
    savedEmptyBody = stringResource(BrowseR.string.saved_empty_body),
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
    translations = stringResource(SettingsR.string.settings_title_translations),
    translationShow = stringResource(SettingsR.string.settings_translation_show),
    translationUnder = stringResource(SettingsR.string.settings_translation_under),
    screen = stringResource(SettingsR.string.settings_title_screen),
    keepScreenOn = stringResource(SettingsR.string.settings_keep_screen_on),
    keepScreenOnSubtitle = stringResource(SettingsR.string.settings_keep_screen_on_subtitle),
    previewArabic = stringResource(SettingsR.string.settings_preview_arabic),
    previewEnglish = stringResource(SettingsR.string.settings_preview_english),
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
    back = stringResource(SettingsR.string.settings_back),
    aboutBody = stringResource(SettingsR.string.about_body),
    aboutSource = stringResource(SettingsR.string.about_content_source),
    aboutExplanation = stringResource(SettingsR.string.about_explanation_source),
    aboutGrade = stringResource(SettingsR.string.about_grade),
    aboutFonts = stringResource(SettingsR.string.about_fonts),
    aboutLicense = stringResource(SettingsR.string.about_version_license),
    privacyBody = stringResource(SettingsR.string.privacy_body),
    close = stringResource(SettingsR.string.action_close),
)

@Composable
private fun searchStrings(): SearchStrings = SearchStrings(
    title = stringResource(SearchR.string.search_sheet_name),
    hint = stringResource(SearchR.string.search_hint),
    clear = stringResource(SearchR.string.search_clear),
    close = stringResource(R.string.action_close),
    filterAll = stringResource(SearchR.string.search_filter_all),
    bukhari = stringResource(SearchR.string.collection_bukhari),
    muslim = stringResource(SearchR.string.collection_muslim),
    emptyTitle = stringResource(SearchR.string.search_empty_title),
    emptyBody = stringResource(SearchR.string.search_empty_body),
    noMatches = stringResource(SearchR.string.search_no_matches),
    noMatchHint = stringResource(SearchR.string.search_no_match_hint),
    failed = stringResource(SearchR.string.search_failed),
    failedBody = stringResource(SearchR.string.search_failed_body),
    retry = stringResource(SearchR.string.search_retry),
    goTo = stringResource(SearchR.string.search_go_to),
    groupCollections = stringResource(SearchR.string.search_group_collections),
    groupBooks = stringResource(SearchR.string.search_group_books),
    groupChapters = stringResource(SearchR.string.search_group_chapters),
    groupHadith = stringResource(SearchR.string.search_group_hadith),
)

@Composable
private fun shareStrings(): ShareStrings = ShareStrings(
    title = stringResource(ReadingR.string.share_sheet_name),
    image = stringResource(ReadingR.string.share_as_image),
    text = stringResource(ReadingR.string.share_as_text),
    preview = stringResource(ReadingR.string.share_preview),
    failed = stringResource(R.string.share_card_failed),
    close = stringResource(R.string.action_close),
)

private fun textCaption(context: Context, hadith: Hadith, book: Book?): String =
    buildString {
        // The text share reads exactly as the picture's head does: one rubric,
        // the collection and the number, the book, and the book's own number.
        // The collection's name is the grade (owner decision, 1.4; 1.0; 0.9
        // built its own caption here).
        append(ShareCard.rubric(context, hadith, book))
        append("\n\n").append(hadith.arabic)
        if (hadith.english.isNotBlank()) append("\n\n").append(hadith.english)
    }

private fun shareImage(
    context: Context,
    file: File,
    unavailable: () -> Unit,
) {
    try {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".share", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
        }
        intent.clipData = ClipData.newRawUri("hadith", uri)
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val chooser = Intent.createChooser(intent, null).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        if (context !is Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    } catch (e: Throwable) {
        Log.e("HadithShare", "the image share could not be opened", e)
        unavailable()
    }
}

private fun shareText(
    context: Context,
    hadith: Hadith,
    book: Book?,
    unavailable: () -> Unit,
) {
    try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, textCaption(context, hadith, book))
        }
        val chooser = Intent.createChooser(intent, null)
        if (context !is Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    } catch (e: Throwable) {
        Log.e("HadithShare", "the text share could not be opened", e)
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
