package dev.keel.foundation.designsystem.motion

import android.app.ActivityManager
import android.content.Context
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Android: "Remove animations" sets the animation scale to 0 (off). Battery saver and low-memory devices
 * count as a limited device (reduced). It is read when the screen is created.
 */
@Composable
internal actual fun rememberSystemMotion(): SystemMotion {
    val context = LocalContext.current
    return remember(context) {
        val scale = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        val power = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val activity = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        SystemMotion(
            off = scale == 0f,
            reduce = false,
            constrained = power?.isPowerSaveMode == true || activity?.isLowRamDevice == true,
        )
    }
}
