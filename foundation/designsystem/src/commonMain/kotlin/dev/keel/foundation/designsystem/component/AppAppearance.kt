package dev.keel.foundation.designsystem.component

import androidx.compose.runtime.Composable

/**
 * Tells the system how the app looks, so its own parts match: the status bar and navigation icons and, on iOS, the
 * keyboard and system sheets. [dark] is how the app looks right now; [forced] is whether the person chose it in
 * Profile › Appearance (if not, the app follows the phone and the system already knows). It is called inside `KeelTheme`.
 */
@Composable
expect fun AppAppearance(dark: Boolean, forced: Boolean)
