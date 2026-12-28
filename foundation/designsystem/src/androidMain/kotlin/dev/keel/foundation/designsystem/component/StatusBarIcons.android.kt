package dev.keel.foundation.designsystem.component

import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.designsystem.theme.KeelTheme
import androidx.compose.ui.graphics.toArgb
import android.graphics.drawable.ColorDrawable
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.View
import android.view.Window
import android.view.WindowInsetsController
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import java.util.WeakHashMap

@Composable
actual fun LightStatusBarIcons(enabled: Boolean) = StatusBarIcons(enabled, dark = false)

@Composable
actual fun DarkStatusBarIcons(enabled: Boolean) = StatusBarIcons(enabled, dark = true)

@Composable
private fun StatusBarIcons(enabled: Boolean, dark: Boolean) {
    val view = LocalView.current
    if (!enabled || view.isInEditMode) return
    DisposableEffect(view, dark) {
        val window = view.context.findActivity()?.window
        val request = IconRequest(dark)
        if (window != null) {
            iconRequests.getOrPut(window) { IconRequests(before = window.darkStatusIcons()) }.open += request
            window.setDarkStatusIcons(dark)
        }
        onDispose {
            val requests = window?.let { iconRequests[it] } ?: return@onDispose
            requests.open -= request
            if (requests.open.isEmpty()) iconRequests.remove(window)
            window.setDarkStatusIcons(requests.open.lastOrNull()?.dark ?: requests.before)
        }
    }
}

/** A screen asking for its icons; each one is its own (compared by identity). */
private class IconRequest(val dark: Boolean)

/**
 * The screens asking for their icons in each window, and how they were before the first one. When moving from one
 * screen to another, the one leaving finishes after the new one has already started: the last one to ask wins and only
 * when none is left does the previous state come back.
 */
private class IconRequests(var before: Boolean, val open: MutableList<IconRequest> = mutableListOf())

private val iconRequests = WeakHashMap<Window, IconRequests>()

/** Whether the app is painted dark in each window ([AppAppearance]). */
private val paintedDark = WeakHashMap<Window, Boolean>()

/**
 * Gives the bars back the icons the app had asked for. The activity calls it after something from outside Compose repainted them:
 * when the system's startup screen leaves, Android applies the bars of the theme, and if the first screen had already asked for light
 * icons they stayed dark over its color. Before the app paints anything, it does nothing.
 */
fun Window.restoreBarIcons() {
    val dark = paintedDark[this] ?: return
    setDarkStatusIcons(iconRequests[this]?.open?.lastOrNull()?.dark ?: !dark)
    setDarkNavigationIcons(!dark)
}

/** Dark icons (for light backgrounds) in the status bar. */
private fun Window.darkStatusIcons(): Boolean {
    // Either of the two flags: on Android 11 `enableEdgeToEdge` sets only the old one.
    @Suppress("DEPRECATION")
    val legacy = decorView.systemUiVisibility and View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR != 0
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return legacy
    val appearance = insetsController?.systemBarsAppearance ?: 0
    return legacy || appearance and WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS != 0
}

private fun Window.setDarkStatusIcons(dark: Boolean) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val flag = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
        insetsController?.setSystemBarsAppearance(if (dark) flag else 0, flag)
    }
    // The old flag too: on Android 11 it wins if it was left set (`enableEdgeToEdge` sets it).
    setLegacyFlag(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR, dark)
}

@Suppress("DEPRECATION")
private fun Window.setLegacyFlag(flag: Int, on: Boolean) {
    val now = decorView.systemUiVisibility
    decorView.systemUiVisibility = if (on) now or flag else now and flag.inv()
}

/**
 * Android: the bar icons are dark with the light app and light with the dark one. If a screen has requested
 * its own icons ([LightStatusBarIcons], [DarkStatusBarIcons]), the status bar ones stay that way and this is what they return to when it leaves.
 * It goes inside the theme: it takes the background color from there.
 */
@Composable
actual fun AppAppearance(dark: Boolean, forced: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    val background = KeelTheme.colors.background.color.toArgb()
    DisposableEffect(view, dark, background) {
        val window = view.context.findActivity()?.window
        if (window != null) {
            paintedDark[window] = dark
            val requests = iconRequests[window]
            if (requests != null) requests.before = !dark else window.setDarkStatusIcons(!dark)
            window.setDarkNavigationIcons(!dark)
            // What the app does not draw (behind the navigation bar) also takes the theme color.
            window.setBackgroundDrawable(ColorDrawable(background))
        }
        onDispose { }
    }
}

private fun Window.setDarkNavigationIcons(dark: Boolean) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val flag = WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
        insetsController?.setSystemBarsAppearance(if (dark) flag else 0, flag)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) setLegacyFlag(View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR, dark)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
