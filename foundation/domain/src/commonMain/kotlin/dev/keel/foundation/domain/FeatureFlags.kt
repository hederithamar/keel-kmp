package dev.keel.foundation.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * A switch for a part of the app: stable [id], [title] for the debug menu (only developers see it)
 * and [default], what it is worth in a store build.
 *
 * It is declared where what it switches on lives and contributed to the graph with `@Provides @IntoSet`; that way it shows up in the
 * debug menu on its own. The base's are in [Flags].
 */
data class FeatureFlag(val id: String, val title: String, val default: Boolean = true)

/** The feature flags the base ships. */
object Flags {
    /** The theme change falls like a curtain; off, it changes at once. */
    val ThemeCurtain = FeatureFlag("theme.curtain", "Animated theme change")
}

/**
 * What the server says about the flags: id → value, only for those it wanted to change. That way something is turned off or on
 * for everyone without publishing a release.
 *
 * The base reads it from a Firestore document (`config/flags`); a project that uses another service (Remote Config,
 * LaunchDarkly, its own) puts another implementation in the graph.
 */
interface RemoteFlags {
    /** The last thing known, also offline (it is saved on the device). Empty if the server says nothing. */
    val values: StateFlow<Map<String, Boolean>>

    /** Asks again. If it fails, [values] stays as it was. */
    suspend fun refresh()
}

/** No server: each flag is worth what the code says. */
object NoRemoteFlags : RemoteFlags {
    override val values: StateFlow<Map<String, Boolean>> = MutableStateFlow(emptyMap())
    override suspend fun refresh() = Unit
}

/**
 * Reads the flags. Each one is worth, in this order: what was changed in the debug menu ([overrides], only in a
 * test build), what the server says ([remote]) and, if nobody says anything, its [FeatureFlag.default].
 */
interface FeatureFlags {
    /** All of them, by title. */
    val all: List<FeatureFlag>

    /** What was changed by hand: id → value. In Compose, observe it so [isOn] is read again. */
    val overrides: StateFlow<Map<String, Boolean>>

    /** What the server says ([RemoteFlags.values]): id → value. */
    val remote: StateFlow<Map<String, Boolean>> get() = NoRemoteFlags.values

    fun isOn(flag: FeatureFlag): Boolean

    /** Changes [flag] on this device; `null` returns it to what it is worth in the store (server or code). */
    fun override(flag: FeatureFlag, on: Boolean?)
}
