package dev.keel.core.domain

import dev.keel.core.common.ThemePreference
import kotlinx.coroutines.flow.StateFlow

/** Profile › Appearance: light, dark or like the phone; saved on the phone. The shell passes it to the theme. */
interface ThemeSettings {
    val preference: StateFlow<ThemePreference>
    fun set(preference: ThemePreference)
}
