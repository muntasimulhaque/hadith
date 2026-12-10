package io.github.muntasimulhaque.hadith

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import io.github.muntasimulhaque.hadith.data.Graph
import io.github.muntasimulhaque.hadith.daily.DailyHadithScheduler

class HadithApp : Application() {

    val graph: Graph by lazy { Graph(this) }

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                DailyHadithScheduler.CHANNEL,
                getString(R.string.daily_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.daily_channel_description)
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }
}
