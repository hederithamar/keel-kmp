package dev.keel.foundation.data.repository

import dev.keel.foundation.domain.GuestModeRepository
import com.russhwolf.settings.Settings
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject

/** Stores on the device that the person already chose to explore without an account. It is not sensitive data. */
@Inject
@ContributesBinding(AppScope::class)
class SettingsGuestModeRepository(private val settings: Settings) : GuestModeRepository {
    override val explored: Boolean get() = settings.getBoolean(KEY, false)
    override fun markExplored() = settings.putBoolean(KEY, true)

    private companion object {
        const val KEY = "guest.explored"
    }
}
