package dev.keel.extras.drawing

import androidx.compose.runtime.Composable

/** On desktop the window adjusts by itself: PRO mode appears when it is wider than tall. */
@Composable
actual fun rememberLandscapeLock(): LandscapeLock? = null
