package io.github.muntasimulhaque.hadith.ui.kit

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Whether the reader has asked the system to reduce motion.
 *
 * The reading's bar settles on a spring, and a reader who has turned animation
 * off should not be given that motion. The value is the animator duration
 * scale, which is 0 when animations are off; a fractional value is a slowed
 * animation and is still wanted. It is read once on a worker, never on the main
 * thread, and starts false so the first frame behaves as it always did (owner
 * decision, 0.8).
 */
@Composable
fun rememberReducedMotion(): State<Boolean> {
    val context = LocalContext.current
    return produceState(initialValue = false, context) {
        value = withContext(Dispatchers.IO) {
            val scale = runCatching {
                Settings.Global.getFloat(
                    context.contentResolver,
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1f,
                )
            }.getOrDefault(1f)
            scale == 0f
        }
    }
}
