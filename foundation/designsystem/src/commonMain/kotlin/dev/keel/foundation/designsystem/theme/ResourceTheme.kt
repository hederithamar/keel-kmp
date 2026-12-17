package dev.keel.foundation.designsystem.theme

import androidx.compose.runtime.Composable

/**
 * Inside [content], "the system theme" is [dark]: that way images that ship a dark version (`drawable-dark` in
 * `composeResources`) follow the theme the person chose in the app and not the phone's. `KeelTheme` sets it; a
 * screen does not call it.
 *
 * It also changes what `isSystemInDarkTheme()` answers in there: whoever needs the phone's real theme reads it
 * outside `KeelTheme` (as the shell does when deciding the theme).
 */
@Composable
internal expect fun ResourceTheme(dark: Boolean, content: @Composable () -> Unit)
