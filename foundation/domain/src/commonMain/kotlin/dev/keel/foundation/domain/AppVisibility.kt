package dev.keel.foundation.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Whether the app is in view (true) or in the background. The shell sets it with the window lifecycle; features that do
 * something when leaving the app use it (e.g. reminding about unread notices).
 */
object AppVisibility {
    private val _foreground = MutableStateFlow(false)
    val foreground: StateFlow<Boolean> = _foreground.asStateFlow()

    fun set(foreground: Boolean) {
        _foreground.value = foreground
    }
}
