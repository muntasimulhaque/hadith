package io.github.muntasimulhaque.hadith.daily

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.muntasimulhaque.hadith.HadithApp
import io.github.muntasimulhaque.hadith.MainActivity
import io.github.muntasimulhaque.hadith.MainViewModel
import io.github.muntasimulhaque.hadith.R
import io.github.muntasimulhaque.hadith.core.DailyDeck
import io.github.muntasimulhaque.hadith.core.Hadith
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/**
 * The daily hadith: one short narration a day, around an hour the reader
 * chooses, as a notification.
 *
 * WorkManager holds one inexact periodic piece of work and it is re-anchored to
 * the next chosen hour at every start, after a boot, after an update, and when
 * the clock or the zone changes. Never an exact alarm: Play accepts those for
 * an alarm clock or a calendar, and this is a nudge (owner decision, 0.1).
 *
 * The work carries no flex window, and that is the whole of the fix that
 * brought the nudge back. A periodic request's first run is not its initial
 * delay: WorkManager runs the first period at `initialDelay + interval - flex`, so
 * a day-long interval with a fifteen minute flex armed the first morning at
 * 23 hours 45 minutes after the hour the reader chose, and the launch re-anchor
 * below restarted that clock at every open, so a reader who opened the app
 * once a day never received one (owner decision, 1.0; 0.9 asked for the flex).
 * Without a flex the first run is the initial delay itself, and each later
 * period counts from the last one; the re-anchor is what puts a morning back
 * on the reader's hour after the phone deferred it.
 */
object DailyHadithScheduler {

    const val CHANNEL = "daily_hadith"

    /**
     * The one id the nudge posts under, for the whole life of the app, so a run
     * that lands twice in one day updates one line in the shade instead of
     * leaving two (owner decision, 1.0; 0.9 used the hadith's sort).
     */
    const val NOTIFICATION_ID = 1

    private const val WORK = "daily-hadith"
    private const val TAG = "HadithDaily"

    /**
     * The channel, created at every app start so a renamed or reworded channel
     * reaches an install that has had it since before the words changed: the
     * system keeps whatever the reader chose and takes only the name and the
     * description from what the app passes (owner decision, 1.0).
     */
    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val name = context.getString(R.string.daily_channel_name)
        val words = context.getString(R.string.daily_channel_description)
        val existing = manager.notificationChannels?.firstOrNull { it.id == CHANNEL }
        if (existing != null && existing.name.toString() == name && existing.description == words) return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, name, NotificationManager.IMPORTANCE_LOW).apply {
                description = words
                setShowBadge(false)
            },
        )
    }

    fun schedule(context: Context, minuteOfDay: Int) {
        val now = System.currentTimeMillis()
        val delay = nextOccurrence(minuteOfDay, now)
        val request = PeriodicWorkRequestBuilder<DailyHadithWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.REPLACE, request)
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK)
    }

    /**
     * Re-anchors the work on every app start, which repairs a dropped schedule
     * and puts the hour back after a deferred morning. It stands back from a
     * worker that is running right now and from a morning the system still
     * owes, because REPLACE cancels what it replaces and either of those would
     * be a morning lost to the app being opened (owner decision, 1.0).
     */
    fun restoreScheduled(context: Context, minuteOfDay: Int) {
        val manager = WorkManager.getInstance(context)
        val owed = runCatching {
            manager.getWorkInfosForUniqueWork(WORK).get().any { info ->
                info.state == WorkInfo.State.RUNNING ||
                    (info.state == WorkInfo.State.ENQUEUED && info.nextScheduleTimeMillis <= System.currentTimeMillis())
            }
        }.onFailure { error -> Log.w(TAG, "the held morning could not be read", error) }.getOrDefault(false)
        if (!owed) schedule(context, minuteOfDay)
    }

    /** Milliseconds from [now] to the next occurrence of the minute, local. */
    fun nextOccurrence(minuteOfDay: Int, now: Long): Long {
        val zone = ZoneId.systemDefault()
        val current = Instant.ofEpochMilli(now).atZone(zone)
        var target = current.toLocalDate().atTime(minuteOfDay / 60, minuteOfDay % 60).atZone(zone)
        if (!target.toInstant().isAfter(current.toInstant())) {
            target = target.plusDays(1)
        }
        return target.toInstant().toEpochMilli() - now
    }
}

/** Posts the day's card, and never throws. */
class DailyHadithWorker(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? HadithApp ?: return Result.success()
        val enabled = runCatching { app.graph.preferences.daily.first() }.getOrDefault(false)
        if (!enabled) return Result.success()
        val hadith = runCatching { withContext(Dispatchers.IO) { today(app) } }.getOrNull() ?: return Result.success()
        runCatching { post(app, hadith) }
        return Result.success()
    }

    private fun today(app: HadithApp): Hadith? {
        val candidates = ArrayList<Int>()
        app.graph.database.query(
            "SELECT sort FROM hadith WHERE length(arabic) <= " + DailyDeck.MAX_TEXT +
                " AND length(english) > 0 AND length(english) <= " + DailyDeck.MAX_TEXT + " ORDER BY sort"
        ).use { rows -> while (rows.moveToNext()) candidates.add(rows.getInt(0)) }
        if (candidates.isEmpty()) return null
        val day = LocalDate.now().toEpochDay()
        val sort = DailyDeck(candidates).card(day)
        if (sort < 0) return null
        return app.graph.search.hadithAt(sort)
    }

    @android.annotation.SuppressLint("MissingPermission", "NotificationPermission")
    private fun post(app: HadithApp, hadith: Hadith) {
        // The permission is checked below, at the one place the notification
        // is posted, and the app asks for it only when the reader turns the
        // daily hadith on (owner decision, 0.1).
        val intent = Intent(app, MainActivity::class.java).apply {
            putExtra(MainViewModel.EXTRA, hadith.reference.toString())
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            app,
            hadith.sort,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val title = app.getString(
            R.string.daily_notification_title,
            app.getString(if (hadith.reference.collection.id == "bukhari") R.string.collection_bukhari else R.string.collection_muslim),
            hadith.reference.number,
        )
        val text = hadith.english.ifBlank { hadith.arabic }
        val public = NotificationCompat.Builder(app, DailyHadithScheduler.CHANNEL)
            .setSmallIcon(R.drawable.ic_mark)
            .setContentTitle(app.getString(R.string.daily_notification_public_title))
            .setContentText(app.getString(R.string.daily_notification_public_body))
            .setContentIntent(pending)
            .build()
        val notification = NotificationCompat.Builder(app, DailyHadithScheduler.CHANNEL)
            .setSmallIcon(R.drawable.ic_mark)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(public)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        if (Build.VERSION.SDK_INT < 33 ||
            app.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            // One id for the whole life of the app, so two runs in a morning
            // update one line instead of leaving two (owner decision, 1.0).
            NotificationManagerCompat.from(app).notify(DailyHadithScheduler.NOTIFICATION_ID, notification)
        }
    }
}

/** Puts the schedule back when a boot, an update, or a new clock moves it. */
class DailyHadithReceiver : BroadcastReceiver() {

    // One scope for the receiver's life, not one per broadcast: broadcasts
    // arrive rarely, and a scope that outlives its work is a leak (0.3).
    private val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent?) {
        // The filter names system broadcasts only; anything else is not ours
        // to act on, whoever sent it.
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED
        ) {
            return
        }
        val app = context.applicationContext as? HadithApp ?: return
        val pending = goAsync()
        scope.launch {
            try {
                try {
                    val enabled = runCatching { app.graph.preferences.daily.first() }.getOrDefault(false)
                    val minute = runCatching { app.graph.preferences.dailyMinute.first() }.getOrDefault(7 * 60)
                    if (enabled) DailyHadithScheduler.schedule(app, minute)
                } catch (e: Throwable) {
                    Log.e("HadithDaily", "the daily schedule could not be restored", e)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
