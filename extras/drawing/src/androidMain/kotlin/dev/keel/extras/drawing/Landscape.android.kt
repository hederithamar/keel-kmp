package dev.keel.extras.drawing

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView

@Composable
actual fun rememberLandscapeLock(): LandscapeLock? {
    val activity = LocalView.current.context.findActivity() ?: return null
    // When going landscape, Android recreates the Activity: what is locked is saved as state and requested again in the new one.
    // It is only released on really leaving (not while rotating).
    var locked by rememberSaveable { mutableStateOf(false) }
    DisposableEffect(activity, locked) {
        // This effect's value, not the current one: when tapping ⟲ the state is already `false` when this effect closes.
        val fixed = locked
        if (fixed) activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose {
            if (fixed && !activity.isChangingConfigurations) activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
    return LandscapeLock(locked) { locked = it }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
