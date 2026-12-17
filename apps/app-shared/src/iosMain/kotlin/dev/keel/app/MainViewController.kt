package dev.keel.app

import platform.darwin.NSObject
import platform.UIKit.UIScrollViewDelegateProtocol
import platform.UIKit.UIScrollView
import platform.CoreGraphics.CGSizeMake
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGPointMake
import kotlinx.cinterop.ExperimentalForeignApi
import dev.keel.foundation.designsystem.layout.ScrollToTopRequests
import androidx.compose.ui.uikit.OnFocusBehavior
import androidx.compose.ui.window.ComposeUIViewController
import platform.Foundation.NSUserDefaults
import platform.UIKit.UIViewController
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.Platform

/** The app's graph on iOS: created once, the first time the screen is requested. */
private val appGraph by lazy { createAppGraph() }

@OptIn(ExperimentalNativeApi::class)
@Suppress("FunctionName", "unused") // Used from Swift
/**
 * The keyboard is placed by each screen and each sheet with its insets (as on Android, `adjustResize` with edge-to-edge): without
 * [OnFocusBehavior.DoNothing], iOS also shifts the whole view to the field and, with a sheet that also rises, the
 * background bounces endlessly (Profile › Your name).
 */
fun MainViewController(): UIViewController {
    installThisApp()
    // Debug only: automated tests sign in or out with an account through launch arguments
    // (`-keel.debug.email …`), which iOS leaves in NSUserDefaults (DebugLogin).
    if (Platform.isDebugBinary) {
        val defaults = NSUserDefaults.standardUserDefaults
        DebugLogin.request(
            defaults.stringForKey("keel.debug.email"),
            defaults.stringForKey("keel.debug.password"),
            defaults.stringForKey("keel.debug.signOut") == "yes",
            defaults.stringForKey("keel.debug.date"),
            defaults.stringForKey("keel.debug.minVersion"),
            defaults.stringForKey("keel.debug.offline") == "yes",
            defaults.stringForKey("keel.debug.emulator"),
            defaults.stringForKey("keel.debug.noTips") == "yes",
            defaults.stringForKey("keel.debug.noticeReminder"),
        )
    }
    return ComposeUIViewController(configure = { onFocusBehavior = OnFocusBehavior.DoNothing }) { KeelApp(appGraph) }
        .also(::installStatusBarTap)
}

/**
 * Tapping the status bar scrolls to the top of the screen, as in any iOS app. The system only reports that
 * tap to a UIKit scrollable view, and Compose places none: a one-point one is added, which is neither seen nor
 * moved, just to receive the notice and pass it to the screen in front ([ScrollToTopRequests]).
 */
@OptIn(ExperimentalForeignApi::class)
private fun installStatusBarTap(controller: UIViewController) {
    val probe = UIScrollView(frame = CGRectMake(0.0, 0.0, 1.0, 1.0))
    probe.setContentSize(CGSizeMake(1.0, 3.0))
    probe.setContentOffset(CGPointMake(0.0, 1.0), animated = false)
    probe.scrollsToTop = true
    probe.showsVerticalScrollIndicator = false
    probe.delegate = statusBarTap
    controller.view.addSubview(probe)
}

/** The system keeps whoever it notifies without retaining it: it stays here so it lives as long as the app. */
private val statusBarTap = object : NSObject(), UIScrollViewDelegateProtocol {
    override fun scrollViewShouldScrollToTop(scrollView: UIScrollView): Boolean {
        ScrollToTopRequests.request()
        return false
    }
}
