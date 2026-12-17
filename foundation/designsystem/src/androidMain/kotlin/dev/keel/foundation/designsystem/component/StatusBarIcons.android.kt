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
actual fun LightStatusBarIcons(enabled: Boolean) {
    val view = LocalView.current
    if (!enabled || view.isInEditMode) return
    DisposableEffect(view) {
        val window = view.context.findActivity()?.window
        if (window != null) {
            val holders = lightIcons.getOrPut(window) { LightIcons(before = window.darkStatusIcons()) }
            holders.count++
            window.setDarkStatusIcons(false)
        }
        onDispose {
            val holders = window?.let { lightIcons[it] } ?: return@onDispose
            if (--holders.count == 0) {
                lightIcons.remove(window)
                window.setDarkStatusIcons(holders.before)
            }
        }
    }
}

/**
 * How many screens ask for light icons in each window and how they were before the first one. When moving from one
 * screen to another, the one leaving finishes after the new one has already started: only the last one restores
 * the previous state.
 */
private class LightIcons(var before: Boolean, var count: Int = 0)

private val lightIcons = WeakHashMap<Window, LightIcons>()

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
 * light icons ([LightStatusBarIcons]), the status bar ones stay that way and this is what they return to when it leaves.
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
            val holders = lightIcons[window]
            if (holders != null) holders.before = !dark else window.setDarkStatusIcons(!dark)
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
