package dev.keel.foundation.data.repository

import dev.keel.foundation.common.MotionPreference
import dev.keel.foundation.domain.MotionSettings
import com.russhwolf.settings.Settings
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Stores on the device how much the person wants the app to move. It is not sensitive data and it never leaves the phone. */
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class SettingsMotionSettings(private val settings: Settings) : MotionSettings {
    private val _preference = MutableStateFlow(read())
    override val preference: StateFlow<MotionPreference> = _preference.asStateFlow()

    override fun set(preference: MotionPreference) {
        settings.putString(KEY, preference.name)
        _preference.value = preference
    }

    private fun read() = settings.getStringOrNull(KEY)?.let { name -> MotionPreference.entries.firstOrNull { it.name == name } } ?: MotionPreference.Auto

    private companion object {
        const val KEY = "motion.preference"
    }
}
