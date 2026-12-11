package io.github.muntasimulhaque.hadith

import android.app.Application
import io.github.muntasimulhaque.hadith.data.Graph
import io.github.muntasimulhaque.hadith.daily.DailyHadithScheduler

class HadithApp : Application() {

    val graph: Graph by lazy { Graph(this) }

    override fun onCreate() {
        super.onCreate()
        // The daily hadith's channel exists from the first launch, so the
        // system's own settings can name it before it ever speaks, and its
        // words are refreshed when they change (owner decision, 1.0).
        DailyHadithScheduler.createChannel(this)
    }
}
