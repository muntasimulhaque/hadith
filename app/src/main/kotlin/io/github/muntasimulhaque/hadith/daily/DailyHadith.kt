package io.github.muntasimulhaque.hadith.daily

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
 */
object DailyHadithScheduler {

    const val CHANNEL = "daily_hadith"
    private const val WORK = "daily-hadith"

    fun schedule(context: Context, minuteOfDay: Int) {
        val now = System.currentTimeMillis()
        val delay = nextOccurrence(minuteOfDay, now)
        // A fifteen-minute flex window keeps the nudge around the chosen hour
        // while staying inexact; the default flex window is the whole day (0.4).
        val request = PeriodicWorkRequestBuilder<DailyHadithWorker>(
            1,
            TimeUnit.DAYS,
            15,
            TimeUnit.MINUTES,
        )
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.REPLACE, request)
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK)
    }

    /**
     * Re-anchors the work on every app start. That repairs a dropped schedule
     * and moves an older schedule onto the narrow flex window (0.4).
     */
    fun restoreScheduled(context: Context, minuteOfDay: Int) {
        schedule(context, minuteOfDay)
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
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(public)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        if (Build.VERSION.SDK_INT < 33 ||
            app.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            NotificationManagerCompat.from(app).notify(hadith.sort, notification)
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
