package dev.keel.extras.drawing

import androidx.compose.runtime.Composable

/** On iPhone the screen goes landscape by rotating the phone (the `Info.plist` accepts both landscape orientations). */
@Composable
actual fun rememberLandscapeLock(): LandscapeLock? = null
