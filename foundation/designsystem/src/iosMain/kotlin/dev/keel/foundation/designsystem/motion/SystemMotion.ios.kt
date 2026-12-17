package dev.keel.foundation.designsystem.motion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.Foundation.NSProcessInfo
import platform.Foundation.lowPowerModeEnabled
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled

/** iOS: "Reduce Motion" (accessibility) and Low Power Mode. */
@Composable
internal actual fun rememberSystemMotion(): SystemMotion = remember {
    SystemMotion(
        off = false,
        reduce = UIAccessibilityIsReduceMotionEnabled(),
        constrained = NSProcessInfo.processInfo.lowPowerModeEnabled,
    )
}
