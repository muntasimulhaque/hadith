package io.github.muntasimulhaque.hadith

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import io.github.muntasimulhaque.hadith.ui.App

class MainActivity : ComponentActivity() {

    private val model: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // The arch stays until the first reading frame, so the paper is never
        // interrupted by a loading page on an ordinary launch (0.4).
        splash.setKeepOnScreenCondition { !model.isSettled() }
        if (Build.VERSION.SDK_INT >= 29) {
            window.isNavigationBarContrastEnforced = false
        }
        setContent {
            App(model)
        }
        model.openFromIntent(intent)
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        model.openFromIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        model.refreshDailyStatus()
    }
}
