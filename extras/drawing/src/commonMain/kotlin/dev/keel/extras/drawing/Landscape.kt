package dev.keel.extras.drawing

import androidx.compose.runtime.Composable

/**
 * Putting the screen in landscape without depending on auto-rotate ("PRO mode"). [locked] says whether it is fixed in landscape;
 * [lock] fixes or releases it. When leaving the screen it is released by itself.
 */
class LandscapeLock(val locked: Boolean, val lock: (Boolean) -> Unit)

/** `null` where the app cannot rotate the screen on its own: there PRO mode appears just by rotating the phone. */
@Composable
expect fun rememberLandscapeLock(): LandscapeLock?
