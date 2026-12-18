package dev.keel.foundation.data.repository

import com.russhwolf.settings.Settings
import dev.keel.foundation.common.ThemePreference
import dev.keel.foundation.domain.ThemeSettings
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Stores on the device whether the person wants the app light, dark or like their phone; until they choose, [default]
 * (`app.theme`). It never leaves the phone.
 */
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class SettingsThemeSettings(
    private val settings: Settings,
    private val default: ThemePreference,
) : ThemeSettings {
    @Inject
    constructor(settings: Settings) : this(settings, ThemePreference.Default)

    private val _preference = MutableStateFlow(read())
    override val preference: StateFlow<ThemePreference> = _preference.asStateFlow()

    override fun set(preference: ThemePreference) {
        if (preference == default) settings.remove(KEY) else settings.putString(KEY, preference.name)
        _preference.value = preference
    }

    private fun read() =
        settings.getStringOrNull(KEY)?.let { name -> ThemePreference.entries.firstOrNull { it.name == name } } ?: default

    private companion object {
        const val KEY = "theme.preference"
    }
}
