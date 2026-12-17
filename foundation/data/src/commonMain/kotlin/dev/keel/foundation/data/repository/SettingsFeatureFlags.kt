package dev.keel.foundation.data.repository

import com.russhwolf.settings.Settings
import dev.keel.foundation.common.DebugOverrides
import dev.keel.foundation.domain.FeatureFlag
import dev.keel.foundation.domain.FeatureFlags
import dev.keel.foundation.domain.Flags
import dev.keel.foundation.domain.NoRemoteFlags
import dev.keel.foundation.domain.RemoteFlags
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The feature flags with what was changed in the debug menu stored on the device. What was changed only counts in a
 * test build ([DebugOverrides.enabled]): a store build gives what the server says ([remote]) or the factory
 * value, even if the device carries changes from an earlier test build.
 */
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class SettingsFeatureFlags(
    private val settings: Settings,
    flags: Set<FeatureFlag>,
    private val remoteFlags: RemoteFlags = NoRemoteFlags,
) : FeatureFlags {
    override val all: List<FeatureFlag> = flags.sortedBy { it.title }
    private val _overrides = MutableStateFlow(read())
    override val overrides: StateFlow<Map<String, Boolean>> = _overrides.asStateFlow()
    override val remote: StateFlow<Map<String, Boolean>> get() = remoteFlags.values

    override fun isOn(flag: FeatureFlag): Boolean =
        (if (DebugOverrides.enabled) _overrides.value[flag.id] else null) ?: inStore(flag)

    override fun override(flag: FeatureFlag, on: Boolean?) {
        // Leaving it as in the store means removing the change: so the "changed" mark only appears when it really differs.
        if (on == null || on == inStore(flag)) settings.remove(key(flag)) else settings.putBoolean(key(flag), on)
        _overrides.value = read()
    }

    /** What applies to whoever downloaded the app from the store: what the server says or, if it says nothing, the code. */
    private fun inStore(flag: FeatureFlag): Boolean = remoteFlags.values.value[flag.id] ?: flag.default

    private fun read(): Map<String, Boolean> =
        all.mapNotNull { flag -> settings.getBooleanOrNull(key(flag))?.let { flag.id to it } }.toMap()

    private fun key(flag: FeatureFlag) = "flag." + flag.id
}

/** The base's feature flags. A project's are contributed the same way, from the module of what they turn on. */
@ContributesTo(AppScope::class)
interface FlagBindings {
    @Provides
    @IntoSet
    fun themeCurtainFlag(): FeatureFlag = Flags.ThemeCurtain
}
