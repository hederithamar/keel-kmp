package dev.keel.foundation.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import platform.UIKit.UIApplication
import platform.UIKit.UIWindow
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIStatusBarStyleDarkContent
import platform.UIKit.UIStatusBarStyleDefault
import platform.UIKit.UIStatusBarStyleLightContent
import platform.UIKit.setStatusBarStyle

/**
 * iOS: the style is set by the application and not the view controller (`UIViewControllerBasedStatusBarAppearance: false`
 * in the Xcode project): SwiftUI's, which wraps Compose, does not ask its child.
 */
@Composable
actual fun LightStatusBarIcons(enabled: Boolean) = StatusBarIcons(enabled, dark = false)

@Composable
actual fun DarkStatusBarIcons(enabled: Boolean) = StatusBarIcons(enabled, dark = true)

@Composable
private fun StatusBarIcons(enabled: Boolean, dark: Boolean) {
    if (!enabled) return
    DisposableEffect(dark) {
        val request = IconRequest(dark)
        iconRequests += request
        applyStatusBar()
        onDispose {
            iconRequests -= request
            applyStatusBar()
        }
    }
}

/** A screen asking for its icons; each one is its own (compared by identity). */
private class IconRequest(val dark: Boolean)

/** The screens asking for their icons: when moving from one to another, the one leaving finishes after the new one has started, so the last one wins. */
private val iconRequests = mutableListOf<IconRequest>()

private fun applyStatusBar() {
    val style = when {
        iconRequests.isNotEmpty() -> if (iconRequests.last().dark) UIStatusBarStyleDarkContent else UIStatusBarStyleLightContent
        appDark == true -> UIStatusBarStyleLightContent
        appDark == false -> UIStatusBarStyleDarkContent
        else -> UIStatusBarStyleDefault
    }
    UIApplication.sharedApplication.setStatusBarStyle(style, animated = true)
}

/** What the person chose in Profile › Appearance: `true` dark, `false` light, `null` as the phone. */
private var appDark: Boolean? = null

/**
 * iOS: with a chosen appearance, the app's windows stay in it (so the keyboard and system sheets
 * match) and so does the status bar; with none chosen, everything goes back to following the phone.
 */
@Composable
actual fun AppAppearance(dark: Boolean, forced: Boolean) {
    DisposableEffect(dark, forced) {
        appDark = if (forced) dark else null
        val style = when (appDark) {
            true -> UIUserInterfaceStyle.UIUserInterfaceStyleDark
            false -> UIUserInterfaceStyle.UIUserInterfaceStyleLight
            null -> UIUserInterfaceStyle.UIUserInterfaceStyleUnspecified
        }
        UIApplication.sharedApplication.windows.forEach { (it as? UIWindow)?.overrideUserInterfaceStyle = style }
        applyStatusBar()
        onDispose { }
    }
}
