package dev.keel.foundation.data.repository

import com.russhwolf.settings.Settings
import dev.keel.foundation.domain.ActiveRole
import dev.keel.foundation.domain.RoleHolding
import dev.keel.foundation.domain.key
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The active place, stored on the device. If the person loses that role, [ActiveRole.of] falls back to the first one. */
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class SettingsActiveRole(private val settings: Settings) : ActiveRole {
    private val _chosen = MutableStateFlow(settings.getStringOrNull(KEY))
    override val chosen: StateFlow<String?> = _chosen.asStateFlow()

    override fun choose(holding: RoleHolding) {
        settings.putString(KEY, holding.key)
        _chosen.value = holding.key
    }

    private companion object {
        const val KEY = "roles.active"
    }
}
